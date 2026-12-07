#!/usr/bin/env python3
"""Run against the real, isolated application. Writes actual HTTP evidence; no mocks."""
import argparse, datetime, json, pathlib, secrets, sys, time, urllib.request, urllib.error
import xml.etree.ElementTree as ET

NS='https://group8.edu/course-registration'
S='http://schemas.xmlsoap.org/soap/envelope/'
ET.register_namespace('soap', S); ET.register_namespace('r', NS)
def tag(name): return '{'+NS+'}'+name
def envelope(op, fields):
    root=ET.Element('{'+S+'}Envelope'); body=ET.SubElement(root,'{'+S+'}Body'); req=ET.SubElement(body,tag(op+'Request'))
    for k,v in fields: ET.SubElement(req,tag(k)).text=str(v)
    return ET.tostring(root,encoding='utf-8',xml_declaration=True)
def require(ok, message):
    if not ok: raise AssertionError(message)
def value(el, name):
    result=el.findtext(tag(name)); require(result is not None, 'Missing '+name); return result

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--endpoint',default='http://localhost:8080/ws')
    parser.add_argument('--evidence',default='docs/azat-soap/live-evidence')
    parser.add_argument('--confirm-test-environment',action='store_true',required=True,help='Confirm this is a disposable test system; creates persistent synthetic records')
    parser.add_argument('--wait',type=int,default=60)
    a=parser.parse_args(); require(a.wait>0,'wait must be positive')
    run=datetime.datetime.now(datetime.timezone.utc).strftime('%Y%m%dT%H%M%SZ')+'-'+secrets.token_hex(3)
    out=pathlib.Path(a.evidence)/run; out.mkdir(parents=True)
    # IDs remain positive Long values, and new runs do not reuse fixed IDs.
    sid=10**12+secrets.randbelow(10**12); sid2=sid+1; cid=sid+2; absent=sid+3
    results=[]; count=0; label='startup'
    def call(op, fields=(), fault=None):
        nonlocal count
        count+=1; stem=out/f'{count:03d}-{op}'; request=envelope(op,fields)
        stem.with_suffix('.request.xml').write_bytes(request)
        req=urllib.request.Request(a.endpoint,data=request,headers={'Content-Type':'text/xml; charset=utf-8','SOAPAction':'""'},method='POST')
        try:
            with urllib.request.urlopen(req,timeout=10) as resp: status=resp.status; body=resp.read()
        except urllib.error.HTTPError as e: status=e.code; body=e.read()
        stem.with_suffix('.response.xml').write_bytes(body)
        stem.with_suffix('.http.txt').write_text(f'HTTP {status}\n',encoding='utf-8')
        try: root=ET.fromstring(body)
        except ET.ParseError as e: raise AssertionError(f'HTTP {status}: response is not XML') from e
        require(root.tag=='{'+S+'}Envelope',f'HTTP {status}: Not SOAP 1.1')
        b=root.find('{'+S+'}Body'); require(b is not None and len(b)==1,'Invalid SOAP Body'); payload=b[0]
        if fault:
            require(status in (400,500),f'Expected SOAP fault HTTP 400/500, got {status}')
            require(payload.tag=='{'+S+'}Fault','Expected SOAP Fault')
            code=payload.findtext('faultcode','').split(':')[-1]; reason=payload.findtext('faultstring','')
            require(code=='Client',f'Expected Client fault, got {code}: {reason}')
            if fault!='XSD': require(fault in reason,f'Expected {fault} in faultstring, got {reason}')
        else:
            require(status==200,f'Expected HTTP 200, got {status}')
            require(payload.tag==tag(op+'Response'),f'Unexpected payload: {payload.tag}')
        return payload
    def check(name, fn):
        nonlocal label
        label=name; start=count
        fn(); results.append({'test':name,'result':'PASS','http_calls':count-start}); print('PASS',name,flush=True)
    def one(op, fields, child):
        root=call(op,fields); node=root.find(tag(child)); require(node is not None,'Missing '+child); return node
    def create_student(s, name):
        n=one('CreateStudent',[('studentId',s),('name',name),('email',f's{s}@example.test')],'student')
        require(value(n,'studentId')==str(s) and value(n,'name')==name and value(n,'email')==f's{s}@example.test','Student response mismatch')
    def get_student():
        n=one('GetStudent',[('studentId',sid)],'student'); require(value(n,'studentId')==str(sid) and value(n,'email')==f's{sid}@example.test','GetStudent mismatch')
    def create_course():
        n=one('CreateCourse',[('courseId',cid),('title','SOAP & Integration'),('capacity',1)],'course'); require(value(n,'courseId')==str(cid) and value(n,'title')=='SOAP & Integration' and value(n,'capacity')=='1' and value(n,'enrolled')=='0','CreateCourse mismatch')
    def course_count(expected):
        n=one('GetCourse',[('courseId',cid)],'course'); require(value(n,'courseId')==str(cid) and int(value(n,'enrolled'))==expected,'Incorrect course occupancy')
    def contains(op, child, field, expected, fields=()):
        nodes=call(op,fields).findall(tag(child)); require(any(value(n,field)==str(expected) for n in nodes),f'{op} missing {expected}'); return nodes
    ids={}
    def submit(key,op,student,action):
        n=one(op,[('studentId',student),('courseId',cid)],'registration'); rid=value(n,'requestId')
        require(rid.isdigit() and int(rid)>0,'Bad requestId'); require(value(n,'status')=='QUEUED' and value(n,'action')==action and value(n,'studentId')==str(student) and value(n,'courseId')==str(cid),'Submission mismatch'); ids[key]=rid
    def await_status(key,expected):
        until=time.monotonic()+a.wait
        while True:
            n=one('GetRegistration',[('requestId',ids[key])],'registration'); actual=value(n,'status')
            require(value(n,'requestId')==ids[key],'Wrong request ID')
            if actual==expected: return
            require(actual=='QUEUED',f'Expected {expected}, got {actual}: {value(n,"message")}')
            require(time.monotonic()<until,f'Timeout waiting for {expected}'); time.sleep(.5)
    def inactive():
        nodes=call('ListStudentRegistrations',[('studentId',sid)]).findall(tag('registration')); require(not any(value(n,'courseId')==str(cid) for n in nodes),'Dropped course still active')
    def faults():
        cases=[('Duplicate student','CreateStudent',[('studentId',sid),('name','Duplicate'),('email','dup@example.test')],'DUPLICATE'),('Duplicate course','CreateCourse',[('courseId',cid),('title','Duplicate'),('capacity',1)],'DUPLICATE'),('Invalid email','CreateStudent',[('studentId',absent),('name','Invalid'),('email','bad-email')],'INVALID_INPUT'),('Blank name','CreateStudent',[('studentId',absent),('name','   '),('email','test@example.test')],'INVALID_INPUT'),('Missing email','CreateStudent',[('studentId',absent),('name','Missing')],'XSD'),('Zero ID','GetStudent',[('studentId',0)],'XSD'),('Long overflow','GetStudent',[('studentId','9223372036854775808')],'XSD'),('Repeated ID','GetStudent',[('studentId',sid),('studentId',sid)],'XSD'),('Capacity zero','CreateCourse',[('courseId',absent),('title','Invalid'),('capacity',0)],'XSD'),('Capacity over limit','CreateCourse',[('courseId',absent),('title','Invalid'),('capacity',10001)],'XSD'),('Unknown student','GetStudent',[('studentId',absent)],'NOT_FOUND'),('Unknown course','GetCourse',[('courseId',absent)],'NOT_FOUND'),('Unknown registration','GetRegistration',[('requestId',9223372036854775807)],'NOT_FOUND'),('Register unknown student','RegisterCourse',[('studentId',absent),('courseId',cid)],'NOT_FOUND')]
        for name,op,fields,reason in cases: check(name,lambda op=op,fields=fields,reason=reason:call(op,fields,reason))
    failed=False
    try:
        # Confirm the target exposes the expected WSDL before sending any writes.
        label='WSDL preflight'
        with urllib.request.urlopen(a.endpoint.rstrip('/')+'/registration.wsdl',timeout=10) as response:
            wsdl=response.read()
        (out/'registration.wsdl').write_bytes(wsdl)
        w=ET.fromstring(wsdl); wns='{http://schemas.xmlsoap.org/wsdl/}'
        expected={'CreateStudent','GetStudent','ListStudents','CreateCourse','GetCourse','ListCourses','RegisterCourse','GetRegistration','ListStudentRegistrations','ListRegistrationRequests','DropCourse'}
        actual={n.get('name') for n in w.findall(wns+'portType/'+wns+'operation')}
        require(w.get('targetNamespace')==NS and expected.issubset(actual),'WSDL does not expose the expected 11 operations')
        check('CreateStudent',lambda:create_student(sid,'SOAP Student A'))
        check('CreateStudent second student',lambda:create_student(sid2,'SOAP Student B'))
        check('GetStudent',get_student)
        check('ListStudents',lambda:contains('ListStudents','student','studentId',sid))
        check('CreateCourse',create_course)
        check('GetCourse empty',lambda:course_count(0))
        check('ListCourses',lambda:contains('ListCourses','course','courseId',cid))
        faults()
        check('RegisterCourse QUEUED',lambda:submit('register','RegisterCourse',sid,'REGISTER'))
        check('GetRegistration ENROLLED',lambda:await_status('register','ENROLLED'))
        check('GetCourse one seat occupied',lambda:course_count(1))
        check('ListStudentRegistrations active',lambda:contains('ListStudentRegistrations','registration','requestId',ids['register'],[('studentId',sid)]))
        check('ListRegistrationRequests history',lambda:contains('ListRegistrationRequests','registration','requestId',ids['register']))
        check('Duplicate enrollment queued',lambda:submit('dup','RegisterCourse',sid,'REGISTER'))
        check('Duplicate enrollment rejected',lambda:await_status('dup','REJECTED'))
        check('Capacity overflow queued',lambda:submit('full','RegisterCourse',sid2,'REGISTER'))
        check('Capacity overflow rejected',lambda:await_status('full','REJECTED'))
        check('Capacity unchanged after rejections',lambda:course_count(1))
        check('DropCourse QUEUED',lambda:submit('drop','DropCourse',sid,'DROP'))
        check('GetRegistration DROPPED',lambda:await_status('drop','DROPPED'))
        check('GetCourse capacity restored',lambda:course_count(0))
        check('ListStudentRegistrations after drop',inactive)
        check('Drop absent enrollment queued',lambda:submit('missingdrop','DropCourse',sid,'DROP'))
        check('Drop absent enrollment rejected',lambda:await_status('missingdrop','REJECTED'))
        check('ListRegistrationRequests drop history',lambda:contains('ListRegistrationRequests','registration','requestId',ids['drop']))
    except Exception as e:
        failed=True; results.append({'test':label,'result':'FAIL','error':str(e)}); print('FAIL',label,repr(e),file=sys.stderr)
    finally:
        report={'run':run,'endpoint':a.endpoint,'studentIds':[sid,sid2],'courseId':cid,'requestIds':ids,'http_calls':count,'passed':sum(r['result']=='PASS' for r in results),'failed':int(failed),'complete':not failed,'tests':results}
        (out/'results.json').write_text(json.dumps(report,indent=2),encoding='utf-8'); print('Evidence:',out)
    return int(failed)
if __name__=='__main__': sys.exit(main())
