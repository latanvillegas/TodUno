import hashlib
import json
from pathlib import Path
import sys
import tempfile
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from toduno_release_gate import private_path, validate_reservation


class ReleaseGateTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.base = Path(self.temp.name)
        self.root = self.base / 'repo'
        (self.root / 'app').mkdir(parents=True)
        self.state = self.base / 'state'
        self.state.mkdir(mode=0o700)
        self.record = self.state / 'reservation.json'
        self.sha = 'a' * 40
        (self.root / 'docs').mkdir()
        self.evidence = self.root / 'docs/RELEASE_0_0_4_PREPARATION.md'
        self.evidence.write_text('Synthetic reviewed release record')
        self.value = dict(commit=self.sha, versionName='0.0.4', versionCode=20004,
                          previous_max=20003, all_channels_reviewed=True,
                          evidence_sha256=hashlib.sha256(self.evidence.read_bytes()).hexdigest())
        self.write_source()
        self.write_record()

    def write_source(self, name='0.0.4', code=20004):
        (self.root / 'app/build.gradle.kts').write_text(f'versionName = "{name}"\nversionCode = {code}\n')

    def write_record(self):
        self.record.write_text(json.dumps(self.value))
        self.record.chmod(0o600)

    def test_valid(self):
        validate_reservation(self.root, self.sha, self.record)
        self.assertEqual(private_path(self.state/'ledger.db', self.root, existing=False), self.state/'ledger.db')

    def test_old_identity(self):
        self.write_source('0.0.3', 20003)
        with self.assertRaises(ValueError):
            validate_reservation(self.root, self.sha, self.record)

    def test_unreviewed(self):
        self.value['all_channels_reviewed'] = False
        self.write_record()
        with self.assertRaises(ValueError):
            validate_reservation(self.root, self.sha, self.record)

    def test_conflict(self):
        self.value['previous_max'] = 20004
        self.write_record()
        with self.assertRaises(ValueError):
            validate_reservation(self.root, self.sha, self.record)

    def test_modified_evidence(self):
        self.evidence.write_text('Changed')
        with self.assertRaises(ValueError):
            validate_reservation(self.root, self.sha, self.record)

    def test_wrong_code(self):
        self.write_source('0.0.4', 20005)
        with self.assertRaises(ValueError):
            validate_reservation(self.root, self.sha, self.record)

    def test_previous_reservation_cannot_be_reused(self):
        self.value.update(versionName='0.0.3', versionCode=20003, previous_max=20002)
        self.write_record()
        with self.assertRaises(ValueError):
            validate_reservation(self.root, self.sha, self.record)

    def test_duplicate_identity(self):
        with (self.root / 'app/build.gradle.kts').open('a') as source:
            source.write('versionCode = 20004\n')
        with self.assertRaises(ValueError):
            validate_reservation(self.root, self.sha, self.record)

    def test_wrong_commit(self):
        with self.assertRaises(ValueError):
            validate_reservation(self.root, 'c'*40, self.record)

    def test_in_checkout(self):
        with self.assertRaises(ValueError):
            private_path(self.root/'ledger.db', self.root, existing=False)

    def test_symlink(self):
        link = self.state/'link.json'
        link.symlink_to(self.record)
        with self.assertRaises(ValueError):
            validate_reservation(self.root, self.sha, link)

    @unittest.skipUnless(sys.platform != 'win32', 'POSIX file modes')
    def test_insecure_record(self):
        self.record.chmod(0o644)
        with self.assertRaises(ValueError):
            validate_reservation(self.root, self.sha, self.record)

    def test_missing_record(self):
        self.record.unlink()
        with self.assertRaises(OSError):
            validate_reservation(self.root, self.sha, self.record)


if __name__ == '__main__':
    unittest.main()
