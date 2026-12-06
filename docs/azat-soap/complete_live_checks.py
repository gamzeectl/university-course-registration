#!/usr/bin/env python3
"""Run the existing real HTTP checks and record a Markdown summary of the actual results."""
import argparse
import datetime
import json
from pathlib import Path
import secrets
import subprocess
import sys


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--confirm-test-environment', action='store_true', required=True,
                        help='Confirms an isolated disposable test database; writes synthetic records')
    parser.add_argument('--endpoint', default='http://localhost:8080/ws')
    parser.add_argument('--wait', type=int, default=60)
    parser.add_argument('--existing-report', type=Path, help='Summarize a saved results.json without sending HTTP requests')
    args = parser.parse_args()
    root = Path(__file__).resolve().parent
    if args.existing_report:
        report_path = args.existing_report.resolve()
        try:
            report_path.relative_to(root / 'live-evidence')
        except ValueError:
            parser.error('existing report must be under docs/azat-soap/live-evidence')
        if report_path.name != 'results.json' or not report_path.is_file():
            parser.error('existing results.json not found')
        exit_code = 0  # Saved report supplies completion and counts, not process exit status.
    else:
        stamp = datetime.datetime.now(datetime.timezone.utc).strftime('%Y%m%dT%H%M%SZ')
        evidence = root / 'live-evidence' / ('session-' + stamp + '-' + secrets.token_hex(3))
        process = subprocess.run([sys.executable, str(root / 'run_soap_checks.py'),
                                  '--confirm-test-environment', '--endpoint', args.endpoint,
                                  '--wait', str(args.wait), '--evidence', str(evidence)])
        reports = list(evidence.glob('*/results.json'))
        if len(reports) != 1:
            print('No unique complete result file; no pass can be claimed.', file=sys.stderr)
            return 1
        report_path = reports[0]
        exit_code = process.returncode
    report = json.loads(report_path.read_text(encoding='utf-8'))
    tests = report['tests']
    passed = sum(t['result'] == 'PASS' for t in tests)
    failed = sum(t['result'] == 'FAIL' for t in tests)
    success = exit_code == 0 and report['complete'] is True and len(tests) == 38 and passed == 38 and failed == 0 and report['passed'] == 38 and report['failed'] == 0 and len({t['test'] for t in tests}) == 38
    def cell(value):
        return str(value).replace('|', '\\|').replace('\n', ' ').replace('\r', ' ')
    lines = ['# Automated live SOAP HTTP verification', '',
             f'- Run: {cell(report["run"])}', f'- Endpoint: {cell(report["endpoint"])}',
             f'- Result: **{"PASS" if success else "FAIL / INCOMPLETE"}**',
             f'- Passed: {passed}/38; failed: {failed}; HTTP calls: {report["http_calls"]}',
             f'- Raw evidence: `{report_path.relative_to(root)}`', '',
             'These results are from the real HTTP runner, not manual SoapUI evidence. '
             'Verify that the application was using the intended PostgreSQL and RabbitMQ configuration.', '',
             '| Check | Result | Notes |', '|---|---|---|']
    lines.extend(f'| {cell(t["test"])} | {cell(t["result"])} | {cell(t.get("error", ""))} |' for t in tests)
    (root / 'automated-live-results.md').write_text('\n'.join(lines)+'\n', encoding='utf-8')
    print(f'Actual live summary: {root / "automated-live-results.md"}')
    return 0 if success else 1


if __name__ == '__main__':
    sys.exit(main())
