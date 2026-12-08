import concurrent.futures
import pathlib
import tempfile
import unittest
from allocate_version import allocate, git, parse_code, REF, MAX

class CounterTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = pathlib.Path(self.temp.name)
        self.remote = self.root / "remote.git"
        git("init", "--bare", str(self.remote))
        self.seed = self.clone("seed")
        git("switch", "-c", "build-counter", cwd=self.seed)
        (self.seed / "version-code.txt").write_text("1\n")
        git("add", "version-code.txt", cwd=self.seed)
        git("commit", "-m", "seed", cwd=self.seed)
        git("push", "origin", REF, cwd=self.seed)

    def clone(self, name):
        dest = self.root / name
        git("clone", str(self.remote), str(dest))
        git("config", "user.name", "test", cwd=dest)
        git("config", "user.email", "test@example.invalid", cwd=dest)
        return dest

    def test_concurrent_reservations_and_rerun(self):
        clones = [self.clone(f"worker{i}") for i in range(5)]
        with concurrent.futures.ThreadPoolExecutor(max_workers=5) as executor:
            codes = list(executor.map(allocate, clones))
        self.assertEqual(list(range(2, 7)), sorted(codes))
        self.assertEqual(7, allocate(clones[0]))

    def test_malformed_and_exhausted(self):
        for raw in ("", "01\n", "2", "-1\n", f"{MAX}\n", f"{MAX+1}\n", "a\n"):
            with self.subTest(raw=raw), self.assertRaises(ValueError):
                parse_code(raw)

    def test_missing_or_corrupt_counter_fails_closed(self):
        (self.seed / "version-code.txt").write_text("corrupt\n")
        git("commit", "-am", "corrupt", cwd=self.seed)
        git("push", "origin", REF, cwd=self.seed)
        with self.assertRaises(ValueError):
            allocate(self.clone("corrupt"))
        git("push", "origin", "--delete", "build-counter", cwd=self.seed)
        with self.assertRaises(Exception):
            allocate(self.clone("missing"))

if __name__ == "__main__":
    unittest.main()
