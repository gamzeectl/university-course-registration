import time, secrets, urllib.request, urllib.error, xml.etree.ElementTree as E
NS="https://group8.edu/course-registration"; SOAP="http://schemas.xmlsoap.org/soap/envelope/"; URL="http://localhost:8080/ws"
def call(op, fault=False, **fields):
    root=E.Element(f"{{{SOAP}}}Envelope"); body=E.SubElement(root,f"{{{SOAP}}}Body"); req=E.SubElement(body,f"{{{NS}}}{op}Request")
    for key,value in fields.items(): E.SubElement(req,f"{{{NS}}}{key}").text=str(value)
    request=urllib.request.Request(URL,E.tostring(root),{"Content-Type":"text/xml; charset=utf-8"})
    try:
        with urllib.request.urlopen(request,timeout=10) as response: raw=response.read()
    except urllib.error.HTTPError as e: raw=e.read()
    out=E.fromstring(raw).find(f"{{{SOAP}}}Body")[0]
    assert (out.tag==f"{{{SOAP}}}Fault") == fault, E.tostring(out)
    if not fault: assert out.tag==f"{{{NS}}}{op}Response",out.tag
    return out
def val(out,name): return out.find(f".//{{{NS}}}{name}").text
def wait(rid,status):
    for i in range(40):
        out=call("GetRegistration",requestId=rid)
        if val(out,"status")==status: return
        assert val(out,"status")=="QUEUED",E.tostring(out)
        time.sleep(.25)
    raise AssertionError("Timed out")
s=secrets.randbelow(10**12)+1;c=secrets.randbelow(10**12)+1
assert val(call("CreateStudent",studentId=s,name="Test Student",email="test@example.edu"),"email")=="test@example.edu"
call("CreateStudent",True,studentId=s,name="Test Student",email="test@example.edu")
assert val(call("GetStudent",studentId=s),"studentId")==str(s)
assert any(x.text==str(s) for x in call("ListStudents").iter(f"{{{NS}}}studentId"))
call("CreateCourse",courseId=c,title="Software",capacity=1)
assert val(call("GetCourse",courseId=c),"capacity")=="1"
assert any(x.text==str(c) for x in call("ListCourses").iter(f"{{{NS}}}courseId"))
rid=val(call("RegisterCourse",studentId=s,courseId=c),"requestId");wait(rid,"ENROLLED")
assert val(call("GetCourse",courseId=c),"enrolled")=="1"
assert val(call("ListStudentRegistrations",studentId=s),"courseId")==str(c)
assert any(x.text==rid for x in call("ListRegistrationRequests").iter(f"{{{NS}}}requestId"))
did=val(call("DropCourse",studentId=s,courseId=c),"requestId");wait(did,"DROPPED")
assert val(call("GetCourse",courseId=c),"enrolled")=="0"
assert len(call("ListStudentRegistrations",studentId=s))==0
call("CreateCourse",True,courseId=c,title="Invalid",capacity=0)
call("CreateStudent",True,studentId=s+1,name="Invalid",email="bad")
print("PASS: all 11 operations, register/drop lifecycle, duplicate and invalid requests")
