
'use strict';

// Local preview only.
// SOAP integration will be added after the backend is ready.

const $ = id => document.getElementById(id);

const key = 'uniregister-premium-demo-v1';

const seed = () => ({
    students: [
        {id: 101, name: 'Alex Morgan', email: 'alex@example.com'},
        {id: 102, name: 'Jamie Lee', email: 'jamie@example.com'},
        {id: 103, name: 'Taylor Reed', email: 'taylor@example.com'}
    ],

    courses: [
        {
            id: 1,
            code: 'SENG315',
            name: 'Software Architectures',
            capacity: 3
        },
        {
            id: 2,
            code: 'SENG311',
            name: 'Software Testing',
            capacity: 4
        },
        {
            id: 3,
            code: 'SENG221',
            name: 'Database Systems',
            capacity: 1
        }
    ],

    enrollments: [
        {student: 101, course: 1},
        {student: 102, course: 3}
    ],

    requests: [
        {
            id: 1001,
            student: 101,
            course: 1,
            action: 'REGISTER',
            status: 'Completed',
            result: 'Enrollment completed'
        },
        {
            id: 1002,
            student: 102,
            course: 3,
            action: 'REGISTER',
            status: 'Completed',
            result: 'Enrollment completed'
        },
        {
            id: 1003,
            student: 103,
            course: 3,
            action: 'REGISTER',
            status: 'Rejected',
            result: 'Course is full'
        }
    ],

    nextRequest: 1004,
    nextCourse: 4
});

let state;

try {
    state = JSON.parse(localStorage.getItem(key)) || seed();
} catch {
    state = seed();
}

// HELPER FUNCTIONS

const esc = x => String(x ?? '').replace(
    /[&<>"']/g,
    c => ({
        '&': '&amp;',
        '<': '&lt;',
        '>': '&gt;',
        '"': '&quot;',
        "'": '&#39;'
    }[c])
);

const save = () => {
    try {
        localStorage.setItem(key, JSON.stringify(state));
    } catch {}
};

const student = id =>
    state.students.find(s => s.id === id);

const course = id =>
    state.courses.find(c => c.id === id);

const used = id =>
    state.enrollments.filter(e => e.course === id).length;

const match = (q, ...values) =>
    values.some(v =>
        String(v ?? '').toLowerCase().includes(q.toLowerCase())
    );

const empty = (n, msg) =>
    `<tr><td colspan="${n}" class="empty">${esc(msg)}</td></tr>`;

const pill = s =>
    `<span class="pill ${esc(s.toLowerCase())}">${esc(s)}</span>`;

// NOTIFICATION

let toastTimer;

function toast(msg, error = false) {
    const t = $('toast');

    t.textContent = msg;
    t.className = error ? 'show error' : 'show';

    clearTimeout(toastTimer);

    toastTimer = setTimeout(() => {
        t.className = '';
    }, 3300);
}

// NAVIGATION

function go(id) {
    const target = $(id);

    if (!target || !target.classList.contains('page')) {
        return;
    }

    document.querySelectorAll('.page').forEach(p => {
        p.classList.toggle('active', p === target);
    });

    document.querySelectorAll('.nav-button').forEach(b => {
        const active = b.dataset.page === id;

        b.classList.toggle('active', active);

        if (active) {
            b.setAttribute('aria-current', 'page');
        } else {
            b.removeAttribute('aria-current');
        }
    });

    $('crumb').textContent = document.querySelector(
        `.nav-button[data-page="${id}"]`
    ).textContent.trim();

    if (location.hash !== `#${id}`) {
        history.replaceState(null, '', `#${id}`);
    }

    window.scrollTo(0, 0);
}

// SELECT OPTIONS

function options(id, items, label) {
    const el = $(id);
    const old = el.value;

    el.innerHTML =
        '<option value="">Choose ' +
        (id.includes('course') ? 'a course' : 'a student') +
        '</option>' +
        items.map(x =>
            `<option value="${x.id}">${esc(label(x))}</option>`
        ).join('');

    if (items.some(x => String(x.id) === old)) {
        el.value = old;
    } else if (id === 'my-student' && items.length) {
        el.value = String(items[0].id);
    }
}

// STUDENT DIRECTORY

function renderStudents() {
    const q = $('student-search').value;

    const rows = state.students.filter(s =>
        match(q, s.id, s.name, s.email)
    );

    $('student-total').textContent =
        `${rows.length} of ${state.students.length} records`;

    $('student-rows').innerHTML = rows.map(s => `
        <tr>
            <td>${s.id}</td>
            <td><b>${esc(s.name)}</b></td>
            <td>${esc(s.email)}</td>
        </tr>
    `).join('') || empty(3, 'No matching students.');
}

// COURSE CATALOG

function renderCourses() {
    const q = $('course-search').value;

    $('course-cards').innerHTML = state.courses
        .filter(c => match(q, c.code, c.name))
        .map(c => {

            const n = used(c.id);
            const left = c.capacity - n;

            return `
                <article class="course-card">

                    <span class="stat-icon blue">
                        <svg><use href="#i-book"/></svg>
                    </span>

                    <span class="course-code">
                        ${esc(c.code)}
                    </span>

                    <h2>${esc(c.name)}</h2>

                    <div class="capacity">
                        <span>${n} / ${c.capacity} enrolled</span>
                        <b>${left} open</b>
                    </div>

                    <div class="progress"
                         role="progressbar"
                         aria-label="Enrollment capacity"
                         aria-valuenow="${n}"
                         aria-valuemin="0"
                         aria-valuemax="${c.capacity}">

                        <span style="width:${100 * n / c.capacity}%"></span>

                    </div>

                    <button class="secondary" data-register="${c.id}">
                        Select course →
                    </button>

                </article>
            `;
        }).join('') || '<p class="empty">No matching courses.</p>';
}

// MY COURSES

function renderMy() {
    const id = Number($('my-student').value);

    $('my-rows').innerHTML = state.enrollments
        .filter(e => e.student === id)
        .map(e => {

            const c = course(e.course);

            return `
                <tr>
                    <td><b>${esc(c.code)}</b></td>
                    <td>${esc(c.name)}</td>
                    <td>${pill('Completed')}</td>
                    <td>
                        <button class="danger-button" data-drop="${c.id}">
                            Drop course
                        </button>
                    </td>
                </tr>
            `;
        }).join('') || empty(4, 'No active enrollments.');
}

// REQUEST HISTORY

function renderRequests() {
    const q = $('request-search').value;
    const f = $('status-filter').value;

    const rows = [...state.requests]
        .reverse()
        .filter(r =>
            (f === 'all' || r.status === f) &&
            match(
                q,
                r.id,
                r.student,
                student(r.student)?.name,
                course(r.course)?.code,
                r.action
            )
        );

    $('request-total').textContent =
        `${rows.length} of ${state.requests.length} requests`;

    $('request-rows').innerHTML = rows.map(r => `
        <tr>
            <td><b>#${r.id}</b></td>
            <td>${esc(student(r.student)?.name || r.student)}</td>
            <td>${esc(course(r.course)?.code || r.course)}</td>
            <td>${esc(r.action)}</td>
            <td>${pill(r.status)}</td>
            <td>${esc(r.result)}</td>
        </tr>
    `).join('') || empty(6, 'No matching requests.');
}

// CAPACITY INFORMATION

function hint() {
    const c = course(Number($('register-course').value));

    $('seat-hint').textContent = c
        ? `${c.capacity - used(c.id)} of ${c.capacity} seats available. Capacity is checked when processing.`
        : 'Select a course to view capacity.';
}

// DASHBOARD

function render() {
    $('student-count').textContent = state.students.length;

    $('course-count').textContent = state.courses.length;

    $('pending-count').textContent = state.requests.filter(
        r => r.status === 'Pending'
    ).length;

    $('registration-count').textContent =
        state.enrollments.length;

    $('recent').innerHTML = [...state.requests]
        .reverse()
        .slice(0, 4)
        .map(r => `
            <div class="activity">

                <span class="stat-icon ${r.status === 'Rejected' ? 'amber' : 'blue'}">
                    <svg>
                        <use href="#i-${r.status === 'Pending' ? 'clock' : 'book'}"/>
                    </svg>
                </span>

                <div>
                    <b>
                        ${esc(course(r.course)?.code || r.course)}
                        · ${esc(r.action === 'DROP' ? 'Drop' : 'Registration')}
                    </b>

                    <small>
                        #${r.id} · ${esc(student(r.student)?.name || r.student)}
                    </small>
                </div>

                ${pill(r.status)}

            </div>
        `).join('') || '<p class="empty">No requests yet.</p>';

    options(
        'register-student',
        state.students,
        s => `${s.name} · ${s.id}`
    );

    options(
        'my-student',
        state.students,
        s => `${s.name} · ${s.id}`
    );

    options(
        'register-course',
        state.courses,
        c => `${c.code} — ${c.name}`
    );

    renderStudents();
    renderCourses();
    renderMy();
    renderRequests();
    hint();
}

function persist() {
    save();
    render();
}

// SIMULATED ASYNCHRONOUS PROCESSING

const timers = new Map();

function schedule(id) {
    if (timers.has(id)) {
        return;
    }

    timers.set(id, setTimeout(() => {

        timers.delete(id);

        const r = state.requests.find(r => r.id === id);

        if (!r || r.status !== 'Pending') {
            return;
        }

        const c = course(r.course);
        const s = student(r.student);

        const i = state.enrollments.findIndex(e =>
            e.student === r.student &&
            e.course === r.course
        );

        let err = '';

        if (!s || !c) {

            err = 'Student or course not found';

        } else if (r.action === 'REGISTER') {

            if (i >= 0) {
                err = 'Already enrolled';

            } else if (used(c.id) >= c.capacity) {
                err = 'Course is full';

            } else {
                state.enrollments.push({
                    student: r.student,
                    course: r.course
                });
            }

        } else if (r.action === 'DROP') {

            if (i < 0) {
                err = 'No active enrollment';

            } else {
                state.enrollments.splice(i, 1);
            }

        } else {

            err = 'Invalid action';

        }

        r.status = err ? 'Rejected' : 'Completed';

        r.result = err || (
            r.action === 'DROP'
                ? 'Course dropped'
                : 'Enrollment completed'
        );

        persist();

        toast(`#${id} · ${r.result}`, !!err);

    }, 1600));
}

// SUBMIT REGISTRATION OR DROP REQUEST

function submit(studentId, courseId, action) {

    if (!student(studentId) || !course(courseId)) {
        toast('Choose a valid student and course.', true);
        return;
    }

    const r = {
        id: state.nextRequest++,
        student: studentId,
        course: courseId,
        action: action,
        status: 'Pending',
        result: 'Awaiting simulated processing'
    };

    state.requests.push(r);

    persist();
    schedule(r.id);
    go('status');

    toast(`Request #${r.id} submitted in demo mode.`);
}

// BUTTON EVENTS

document.addEventListener('click', e => {

    const b = e.target.closest(
        '[data-page],[data-go],[data-register],[data-drop]'
    );

    if (!b) {
        return;
    }

    e.preventDefault();

    if (b.dataset.page || b.dataset.go) {

        go(b.dataset.page || b.dataset.go);

    } else if (b.dataset.register) {

        go('registration');

        $('register-course').value = b.dataset.register;

        hint();

    } else if (b.dataset.drop) {

        if (confirm('Submit a demo drop request for this course?')) {

            submit(
                Number($('my-student').value),
                Number(b.dataset.drop),
                'DROP'
            );
        }
    }
});

// ADD STUDENT

$('student-form').addEventListener('submit', e => {

    e.preventDefault();

    const f = new FormData(e.target);

    const id = Number(f.get('id'));
    const name = f.get('name').trim();
    const email = f.get('email').trim();

    if (!Number.isSafeInteger(id) || id <= 0 || !name || !email) {
        toast('Enter valid student details.', true);
        return;
    }

    if (
        student(id) ||
        state.students.some(
            s => s.email.toLowerCase() === email.toLowerCase()
        )
    ) {
        toast('Student ID or email already exists.', true);
        return;
    }

    state.students.push({id, name, email});

    e.target.reset();

    persist();

    toast('Student added to demo data.');
});

// ADD COURSE

$('course-form').addEventListener('submit', e => {

    e.preventDefault();

    const f = new FormData(e.target);

    const code = f.get('code').trim().toUpperCase();
    const name = f.get('name').trim();
    const capacity = Number(f.get('capacity'));

    if (
        !code ||
        !name ||
        !Number.isInteger(capacity) ||
        capacity < 1 ||
        capacity > 10000
    ) {
        toast('Enter valid course details.', true);
        return;
    }

    if (state.courses.some(c => c.code === code)) {
        toast('Course code already exists.', true);
        return;
    }

    state.courses.push({
        id: state.nextCourse++,
        code,
        name,
        capacity
    });

    e.target.reset();

    persist();

    toast('Course added to demo data.');
});

// REGISTER STUDENT

$('registration-form').addEventListener('submit', e => {

    e.preventDefault();

    submit(
        Number($('register-student').value),
        Number($('register-course').value),
        'REGISTER'
    );
});

// SEARCH AND FILTER EVENTS

$('student-search').addEventListener('input', renderStudents);

$('course-search').addEventListener('input', renderCourses);

$('my-student').addEventListener('change', renderMy);

$('register-course').addEventListener('change', hint);

$('request-search').addEventListener('input', renderRequests);

$('status-filter').addEventListener('change', renderRequests);

// RESET DEMO

$('reset-demo').addEventListener('click', () => {

    if (!confirm('Reset all local demo changes?')) {
        return;
    }

    timers.forEach(clearTimeout);
    timers.clear();

    state = seed();

    persist();
    go('dashboard');

    toast('Demo data reset.');
});

// INITIALIZATION

window.addEventListener('hashchange', () => {
    go(location.hash.slice(1) || 'dashboard');
});

render();

go(location.hash.slice(1) || 'dashboard');

state.requests
    .filter(r => r.status === 'Pending')
    .forEach(r => schedule(r.id));
