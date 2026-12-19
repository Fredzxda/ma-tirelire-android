import os
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

CHECK = Path(__file__).resolve().parents[1] / 'tools' / 'check-staged.py'


class StagedGuard(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.repo = Path(tmp.name)
        self.git('init', '-q')

    def git(self, *args):
        subprocess.run(['git', *args], cwd=self.repo, check=True, capture_output=True)

    def write(self, name, content):
        path = self.repo / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content, encoding='utf-8')
        return path

    def scan(self):
        return subprocess.run([sys.executable, str(CHECK)], cwd=self.repo,
                              capture_output=True, text=True, env=os.environ.copy())

    def test_scans_index_not_worktree(self):
        p = self.write('file with spaces.txt', 'ok\n')
        dummy = 'password' + ' = "synth-test-private-value"\n'
        self.git('add', '--', p.name)
        self.write(p.name, dummy)
        self.assertEqual(self.scan().returncode, 0)
        self.git('add', '--', p.name)
        self.write(p.name, 'ok\n')
        report = self.scan()
        self.assertEqual(report.returncode, 1)
        self.assertIn(p.name, report.stderr)
        self.assertNotIn('synth-test-private-value', report.stderr)

    def test_blocks_forced_private_and_generated_files(self):
        for name in ('tools/device.local.json', '.pr-work/tmp.txt', 'local/archive.mtbk'):
            self.write(name, 'fixture\n')
            self.git('add', '-f', '--', name)
        report = self.scan()
        self.assertEqual(report.returncode, 1)
        self.assertIn('device.local.json', report.stderr)
        self.assertIn('archive.mtbk', report.stderr)

    def test_does_not_match_patch_headers(self):
        p = self.write('password' + ' = "synth-test-private-value".txt', 'ordinary text\n')
        self.git('add', '--', p.name)
        self.assertEqual(self.scan().returncode, 0)


if __name__ == '__main__':
    unittest.main()
