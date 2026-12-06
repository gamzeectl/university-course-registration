'use strict';

// SOAP workspace. The server is the source of truth.
const $ = id => document.getElementById(id);
const esc = x => String(x ?? '').replace(/[&<>"']/g, c => ({
    '&':'&amp;', '<':'&lt;', '>':'&gt;', '"':'&quot;', "'":'&#39;'
}[c]));
const validId = x =>
    /^[1-9][0-9]{0,18}$/.test(x) &&
    BigInt(x) <= 9223372036854775807n;
const match = (q, ...values) => values.some(v => String(v ?? '').toLowerCase().includes(q.toLowerCase()));
const empty = (n, msg) => `<tr><td colspan="${n}" class="empty">${esc(msg)}</td></tr>`;
const pill = s => `<span class="pill ${({QUEUED:'pending',ENROLLED:'completed',REJECTED:'rejected',DROPPED:'completed',UNAVAILABLE:'pending'})[s] || ''}">${esc(s)}</span>`;
const students = new Map();
const requests = new Map();
let courses = null;
let catalogError = '';
let busy = false;
let toastTimer;
const storageKey = 'uniregister-soap-request-ids-v1';

// Store only server-issued / successfully retrieved request IDs, never fabricated statuses.
try {
    const ids = JSON.parse(sessionStorage.getItem(storageKey) || '[]');
    if (Array.isArray(ids)) for (const id of ids) {
        if (typeof id === 'string' && validId(id)) requests.set(id, {id, status:'UNAVAILABLE', message:'Not yet refreshed'});
    }
} catch {}
function saveIds() {
    try { sessionStorage.setItem(storageKey, JSON.stringify([...requests.keys()])); } catch {}
}
function toast(msg, error = false) {
    const t = $('toast');
    t.textContent = msg;
    t.className = error ? 'show error' : 'show';
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => t.className = '', 5500);
}
function connection(label) { $('connection').textContent = label; }
function go(id) {
    const target = $(id);
    if (!target || !target.classList.contains('page')) return;
    document.querySelectorAll('.page').forEach(p => p.classList.toggle('active', p === target));
    document.querySelectorAll('.nav-button').forEach(b => {
        const active = b.dataset.page === id;
        b.classList.toggle('active', active);
        if (active) b.setAttribute('aria-current', 'page'); else b.removeAttribute('aria-current');
    });
    $('crumb').textContent = document.querySelector(`.nav-button[data-page="${id}"]`).textContent.trim();
    if (location.hash !== `#${id}`) history.replaceState(null, '', `#${id}`);
    window.scrollTo(0, 0);
    if (id === 'my-courses' &&
    validId($('my-student').value.trim())) {
    run(loadMyCourses);
}
}
function child(response, name) {
    const node = response.getElementsByTagNameNS(NS, name)[0];
    if (!node) throw new Error(`Missing ${name} in SOAP response`);
    return node;
}
function parseStudent(response) {
    const s = response.localName === 'student'
        ? response
        : child(response, 'student');

    const id = readField(s, 'studentId');
    const name = readField(s, 'name');
    const email = readField(s, 'email');

    if (!validId(id) || !name || !email)
        throw new Error('Invalid student response');

    return {id, name, email};
}
function parseCourse(c) {
    const id = readField(c,'courseId'), name = readField(c,'title');
    const rawCapacity = readField(c,'capacity'), rawEnrolled = readField(c,'enrolled');
    const capacity = Number(rawCapacity), enrolled = Number(rawEnrolled);
    if (!validId(id) || !name || !rawCapacity || !rawEnrolled || !Number.isInteger(capacity) || capacity < 1 || capacity > 10000 || !Number.isInteger(enrolled) || enrolled < 0 || enrolled > capacity) throw new Error('Invalid course response');
    return {id, name, capacity, enrolled};
}
function parseRegistration(response) {
    const r = response.localName === 'registration'
        ? response
        : child(response, 'registration');

    const id = readField(r, 'requestId');
    const student = readField(r, 'studentId');
    const course = readField(r, 'courseId');
    const status = readField(r, 'status');
    const message = readField(r, 'message');
    const action = readField(r, 'action');

    if (![id, student, course].every(validId) ||
        !['QUEUED', 'ENROLLED', 'REJECTED', 'DROPPED'].includes(status)) {
        throw new Error('Invalid registration response');
    }

    return {id, student, course, status, message, action};
}
const courseById = id => courses?.find(c => c.id === id);
function renderStudents() {
    const q = $('student-search').value;

    const rows = [...students.values()].filter(
        s => match(q, s.id, s.name, s.email)
    );

    $('student-total').textContent =
        `${rows.length} of ${students.size} students`;

    $('student-rows').innerHTML = rows.map(s => `
        <tr>
            <td>${esc(s.id)}</td>
            <td><b>${esc(s.name)}</b></td>
            <td>${esc(s.email)}</td>
        </tr>
    `).join('') || empty(3, 'No matching students.');
}
function renderCourses() {
    const q = $('course-search').value;
    $('course-cards').innerHTML = courses === null
        ? `<p class="empty">${esc(catalogError || 'Loading course catalog…')}</p>`
        : courses.filter(c => match(q,c.id,c.name)).map(c => `
        <article class="course-card">
            <span class="stat-icon blue"><svg><use href="#i-book"/></svg></span>
            <span class="course-code">${esc(c.id)}</span><h2>${esc(c.name)}</h2>
            <div class="capacity"><span>${c.enrolled} / ${c.capacity} enrolled</span><b>${c.capacity-c.enrolled} open</b></div>
            <div class="progress" role="progressbar" aria-label="Enrollment capacity" aria-valuenow="${c.enrolled}" aria-valuemin="0" aria-valuemax="${c.capacity}"><span style="width:${100*c.enrolled/c.capacity}%"></span></div>
            <button class="secondary" data-register="${esc(c.id)}">Select course →</button>
        </article>`).join('') || '<p class="empty">No matching courses.</p>';
}
let activeEnrollments = [];

async function loadMyCourses() {
    const studentId = $('my-student').value.trim();

    if (!validId(studentId))
        throw new Error('Enter a valid student ID.');

    activeEnrollments = [];
    renderMy();

    const response = await soapRequest(
        'ListStudentRegistrations',
        {studentId}
    );

    activeEnrollments = [
        ...response.getElementsByTagNameNS(NS, 'registration')
    ].map(parseRegistration);

    renderMy();
}

function renderMy() {
    const id = $('my-student').value.trim();

    const rows = activeEnrollments.filter(
        r => r.status === 'ENROLLED' && r.student === id
    );

    $('my-rows').innerHTML = rows.map(r => `
        <tr>
            <td><b>${esc(r.course)}</b></td>
            <td>${esc(courseById(r.course)?.name || '—')}</td>
            <td>${pill(r.status)}</td>
            <td>${esc(r.id)}</td>
            <td>
                <button type="button" class="secondary"
                    data-drop="${esc(r.course)}"
                    data-student="${esc(r.student)}">
                    Drop course
                </button>
            </td>
        </tr>
    `).join('') || empty(5, 'Load courses using your student ID.');
}
function renderRequests() {
    const q = $('request-search').value, f = $('status-filter').value;
    const rows = [...requests.values()].reverse().filter(r => (f==='all'||r.status===f) && match(q,r.id,r.student,students.get(r.student)?.name,r.course,r.status));
    $('request-total').textContent = `${rows.length} of ${requests.size} tracked requests`;
    $('request-rows').innerHTML = rows.map(r => `<tr><td><b>${esc(r.id)}</b><br><button type="button" class="text-button" data-check="${esc(r.id)}">Check status</button></td><td>${esc(students.get(r.student)?.name || r.student || '—')}</td><td>${esc(r.course || '—')}</td><td>${esc(r.action || '—')}</td><td>${pill(r.status)}</td><td>${esc(r.message)}</td></tr>`).join('') || empty(6,'No matching tracked requests.');
}
function renderOptions() {
    const el = $('register-course'), old = el.value;
    el.innerHTML = '<option value="">Choose a course</option>' + (courses || []).map(c => `<option value="${esc(c.id)}">${esc(c.id)} — ${esc(c.name)}</option>`).join('');
    if (courseById(old)) el.value = old;
    hint();
}
function hint() {
    const c = courseById($('register-course').value);
    $('seat-hint').textContent = c ? `${c.capacity-c.enrolled} of ${c.capacity} seats available at last refresh. The server checks capacity when processing.` : 'Select a course to view capacity.';
}
function render() {
    $('student-count').textContent = students.size;
    $('course-count').textContent = courses === null ? '—' : courses.length;
    $('pending-count').textContent = [...requests.values()].some(r=>r.status==='UNAVAILABLE') ? '—' : [...requests.values()].filter(r=>r.status==='QUEUED').length;
    $('registration-count').textContent = courses === null ? '—' : courses.reduce((sum,c)=>sum+c.enrolled,0);
    $('recent').innerHTML = [...requests.values()].reverse().slice(0,4).map(r=>`<div class="activity"><span class="stat-icon blue"><svg><use href="#i-clock"/></svg></span><div><b>${esc(r.course || 'Request')} · Registration</b><small>${esc(r.id)}</small></div>${pill(r.status)}</div>`).join('') || '<p class="empty">No tracked requests yet.</p>';
    renderStudents(); renderCourses(); renderMy(); renderRequests(); renderOptions();
}
async function loadStudents() {
    const response = await soapRequest('ListStudents');

    const list = [
        ...response.getElementsByTagNameNS(NS, 'student')
    ].map(parseStudent);

    students.clear();

    for (const s of list) {
        students.set(s.id, s);
    }

    render();
}
async function checkRequest(id) {
    try {
        const r = parseRegistration(
            await soapRequest('GetRegistration', {
                requestId: id
            })
        );

        if (r.id !== id)
            throw new Error('Request ID mismatch');

        requests.set(id, r);
        saveIds();

        if (r.status === 'DROPPED') {
            activeEnrollments = activeEnrollments.filter(
                e => !(e.student === r.student &&
                       e.course === r.course)
            );
        }

        return r;

    } catch (e) {
        if (requests.has(id))
            requests.set(id, {
                ...requests.get(id),
                status: 'UNAVAILABLE',
                message: e.message
            });

        throw e;
    } finally {
        render();
    }
}

async function refreshRequests() {
    const response = await soapRequest(
        'ListRegistrationRequests'
    );

    const list = [
        ...response.getElementsByTagNameNS(NS, 'registration')
    ].map(parseRegistration);

    requests.clear();

    for (const r of list) {
        requests.set(r.id, r);
    }

    saveIds();
    render();

    return 0;
}

async function loadCourses() {
    try {
        const response = await soapRequest('ListCourses');

        courses = [
            ...response.getElementsByTagNameNS(NS, 'course')
        ].map(parseCourse);

        catalogError = '';
        connection('SOAP connected');

    } catch (e) {
        courses = null;
        catalogError = 'Course catalog unavailable: ' + e.message;
        connection('API catalog unavailable');
        throw e;

    } finally {
        render();
    }
}
async function refreshAll() {
    const results = await Promise.allSettled([
        loadStudents(),
        loadCourses(),
        refreshRequests()
    ]);

    const names = ['Students', 'Courses', 'Requests'];

    const errors = results.flatMap((result, i) => {
        if (result.status === 'rejected') {
            console.error(names[i], result.reason);
            return [`${names[i]}: ${result.reason.message}`];
        }
        return [];
    });

    if (errors.length) {
        toast(errors.join(' | '), true);
    } else {
        toast('All data refreshed successfully.');
    }
}
// One active operation at a time; never automatically repeat a write.
async function run(action, button) {
    if (busy) return;
    busy = true;
    if (button) button.disabled = true;
    try { await action(); }
    catch (e) { toast(e.message || 'SOAP request failed',true); }
    finally { busy = false; if (button) button.disabled = false; }
}
function bindForm(id, action) {
    $(id).addEventListener('submit',e=>{
        e.preventDefault();
        const form = e.currentTarget, data = new FormData(form);
        run(()=>action(form,data),form.querySelector('[type="submit"]'));
    });
}
function getId(data,key) {
    const id = String(data.get(key) || '').trim();
    if (!validId(id)) throw new Error('Enter a valid positive numeric ID.');
    return id;
}
function getText(data,key) {
    const text = String(data.get(key) || '').trim();
    if (!text || text.length>120) throw new Error('Enter a name or title of 1–120 characters.');
    return text;
}
bindForm('student-form',async(form,data)=>{
    const id=getId(data,'id');
    const name=getText(data,'name');
    const email=String(data.get('email') || '').trim();

    if(!email || email.length>254)
        throw new Error('Enter a valid email address.');

    const s=parseStudent(await soapRequest('CreateStudent',{
        studentId:id,
        name,
        email
    }));

    if(s.id!==id) throw new Error('Student ID mismatch');
    students.set(s.id,s);
    form.reset();
    $('register-student').value=s.id;
    render();
    toast('Student created through SOAP.');
});

bindForm('student-lookup', async (form, data) => {
    const id = getId(data, 'studentId');

    await loadStudents();

    const student = students.get(id);

    if (!student) {
        throw new Error(`Student ${id} not found.`);
    }

    $('student-search').value = id;
    $('register-student').value = student.id;

    render();
    toast(`Student found: ${student.name}`);
});

bindForm('course-form',async(form,data)=>{
    const id=getId(data,'code'), title=getText(data,'name'), capacity=Number(data.get('capacity'));
    if(!Number.isInteger(capacity)||capacity<1||capacity>10000) throw new Error('Capacity must be between 1 and 10000.');
    const c=parseCourse(child(await soapRequest('CreateCourse',{courseId:id,title,capacity}),'course'));
    if(c.id!==id) throw new Error('Course ID mismatch');
    form.reset();
    try { await loadCourses(); toast('Course created through SOAP.'); }
    catch(e) { toast('Course created, but catalog refresh failed: '+e.message,true); }
});
bindForm('registration-form',async(form,data)=>{
    const studentId=getId(data,'student'), courseId=getId(data,'course');
    let r;
    try {
        r=parseRegistration(await soapRequest('RegisterCourse',{studentId,courseId}));
        if(r.student!==studentId||r.course!==courseId) throw new Error('Registration response mismatch');
    } catch(e) { throw new Error(e.message+' — If the outcome is uncertain, do not blindly resubmit.'); }
    requests.set(r.id,r); saveIds(); $('request-lookup').elements.requestId.value=r.id;
    render(); go('status'); toast(`Request ${r.status}: ${r.id}`);
});
bindForm('request-lookup',async(form,data)=>{
    const r=await checkRequest(getId(data,'requestId'));
    try { await loadCourses(); } catch(e) { toast(`Status: ${r.status}. Catalog refresh failed: ${e.message}`,true); return; }
    toast(`Current status: ${r.status}`,r.status==='REJECTED');
});
document.addEventListener('click',e=>{
    const b=e.target.closest('[data-page],[data-go],[data-register],[data-check]');
    if(!b) return;
    e.preventDefault();
    if(b.dataset.page||b.dataset.go) go(b.dataset.page||b.dataset.go);
    else if(b.dataset.register) { go('registration'); $('register-course').value=b.dataset.register; hint(); }
    else if(b.dataset.check) {
        const id=b.dataset.check; $('request-lookup').elements.requestId.value=id;
        run(async()=>{const r=await checkRequest(id); await loadCourses(); toast(`Current status: ${r.status}`,r.status==='REJECTED');},b);
    }
});
$('refresh-all').addEventListener('click',e=>run(refreshAll,e.currentTarget));
$('refresh-courses').addEventListener('click',e=>run(async()=>{await loadCourses(); toast('Course catalog refreshed.');},e.currentTarget));
$('refresh-requests').addEventListener('click',e=>run(refreshAll,e.currentTarget));
$('student-search').addEventListener('input',renderStudents);
$('course-search').addEventListener('input',renderCourses);
$('my-student').addEventListener('input',renderMy);
$('register-course').addEventListener('change',hint);
$('request-search').addEventListener('input',renderRequests);
$('status-filter').addEventListener('change',renderRequests);
window.addEventListener('hashchange',()=>go(location.hash.slice(1)||'dashboard'));
render(); go(location.hash.slice(1)||'dashboard'); run(refreshAll);

$('load-my-courses').addEventListener('click', e => {
    run(loadMyCourses, e.currentTarget);
});

document.addEventListener('click', e => {
    const b = e.target.closest('[data-drop]');
    if (!b) return;

    if (!confirm('Are you sure you want to drop this course?'))
        return;

    run(async () => {
        const r = parseRegistration(
            await soapRequest('DropCourse', {
                studentId: b.dataset.student,
                courseId: b.dataset.drop
            })
        );

        requests.set(r.id, r);
        saveIds();

        $('request-lookup').elements.requestId.value = r.id;

        render();
        go('status');

        toast(`Drop request: ${r.status}`);
    }, b);
});