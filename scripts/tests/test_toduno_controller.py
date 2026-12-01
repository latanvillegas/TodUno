"""Offline tests; fixtures never authorize a real dispatch."""
import hashlib
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch
import zipfile

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import toduno_controller as adapter


class ControllerArchiveTest(unittest.TestCase):
    def test_both_reviewed_layouts_extract_only_expected_members(self):
        self.assertEqual(len(adapter.REVIEWED_ARCHIVES), 2)
        self.assertIn(adapter.ARCHIVE_SHA256, adapter.REVIEWED_ARCHIVES)
        self.assertIn(adapter.ADAPTIVE_CANDIDATE_SHA256, adapter.REVIEWED_ARCHIVES)
        for prefix in adapter.REVIEWED_ARCHIVES.values():
            with self.subTest(prefix=prefix), tempfile.TemporaryDirectory() as temp:
                root = Path(temp)
                archive = root / 'fixture.zip'
                output = root / 'output'
                output.mkdir()
                with zipfile.ZipFile(archive, 'w') as z:
                    z.writestr(prefix + 'controller.py', b'controller fixture')
                    z.writestr(prefix + 'engine.py', b'engine fixture')
                    z.writestr(prefix + 'check_wrapper.py', b'untrusted starter fixture')
                    z.writestr(prefix + 'extra.py', b'extra fixture')
                digest = hashlib.sha256(archive.read_bytes()).hexdigest()
                with patch.object(adapter, 'REVIEWED_ARCHIVES', {digest: prefix}):
                    adapter.prepare(archive, output)
                self.assertEqual({p.name for p in output.iterdir()},
                                 {'controller.py', 'engine.py', 'check_wrapper.py'})
                self.assertEqual((output / 'controller.py').read_bytes(), b'controller fixture')
                self.assertEqual((output / 'engine.py').read_bytes(), b'engine fixture')
                verifier = Path(adapter.__file__).with_name('toduno_check_wrapper.py')
                self.assertEqual((output / 'check_wrapper.py').read_bytes(), verifier.read_bytes())

    def test_unknown_archive_rejected_before_extraction(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            archive = root / 'unknown.zip'
            archive.write_bytes(b'not reviewed')
            output = root / 'output'
            output.mkdir()
            with self.assertRaises(ValueError):
                adapter.prepare(archive, output)
            self.assertEqual(list(output.iterdir()), [])

    def test_dispatch_requires_private_state_and_reservation(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            args = ['toduno_controller.py', '--root', str(root), '--commit', 'a' * 40,
                    '--skill', str(root / 'unused.zip'), 'dispatch']
            with patch.object(sys, 'argv', args), patch.object(adapter.subprocess, 'run') as run:
                self.assertEqual(adapter.main(), 1)
                run.assert_not_called()
            state = root / 'state'
            state.mkdir(mode=0o700)
            checkout = root / 'checkout'
            checkout.mkdir()
            args = ['toduno_controller.py', '--root', str(checkout), '--commit', 'a' * 40,
                    '--skill', str(root / 'unused.zip'), '--db', str(state / 'ledger.db'), 'dispatch']
            with patch.object(sys, 'argv', args), patch.object(adapter.subprocess, 'run') as run:
                self.assertEqual(adapter.main(), 1)
                run.assert_not_called()


if __name__ == '__main__':
    unittest.main()
