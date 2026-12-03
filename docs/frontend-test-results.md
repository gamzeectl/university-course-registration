
# Frontend Test Results

## Test Environment

- Operating System: macOS
- Browser: Google Chrome
- Frontend: HTML, CSS and JavaScript
- Server: Local Python HTTP Server
- Mode: Frontend Demo
- Test Method: Manual Functional Testing

## Test Cases

| ID | Test Case | Expected Result | Result |
|---|---|---|---|
| UI01 | Open Dashboard | Statistics are displayed | Not recorded |
| UI02 | Add Student | Student appears in the directory | Not recorded |
| UI03 | Search Student | Matching student is displayed | Not recorded |
| UI04 | Duplicate Student | Duplicate record is rejected | Not recorded |
| UI05 | Add Course | Course appears in the catalog | Not recorded |
| UI06 | Search Course | Matching course is displayed | Not recorded |
| UI07 | Register Course | Request is created | Not recorded |
| UI08 | Request Processing | Pending changes to Completed | Not recorded |
| UI09 | Duplicate Enrollment | Request is rejected | Not recorded |
| UI10 | Full Course Capacity | Request is rejected | Not recorded |
| UI11 | My Courses | Active enrollments are displayed | Not recorded |
| UI12 | Drop Course | Enrollment is removed | Not recorded |
| UI13 | Capacity Update | Available seats increase after drop | Not recorded |
| UI14 | Page Refresh | Local demo data is preserved | Not recorded |
| UI15 | Responsive Layout | Interface adapts to smaller screens | Not recorded |

## Limitations

These tests cover the frontend prototype only.

The current frontend uses local storage and simulated
asynchronous processing.

SOAP API, RabbitMQ and PostgreSQL end-to-end tests
will be performed after the backend integration.
