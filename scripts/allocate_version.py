"""Allocate on a dedicated Git ref using non-force fast-forward pushes."""
import re
import subprocess
import time
import uuid

REF = "refs/heads/build-counter"
MAX = 2_100_000_000

def git(*args, data=None, check=True, cwd=None):
    return subprocess.run(["git", *args], input=data, text=True, capture_output=True,
                          check=check, cwd=cwd)

def read_head(cwd):
    git("fetch", "--no-tags", "origin", REF, cwd=cwd)
    return git("rev-parse", "FETCH_HEAD", cwd=cwd).stdout.strip()

def parse_code(raw):
    if not re.fullmatch(r"[1-9][0-9]{0,9}\n", raw):
        raise ValueError("Malformed counter")
    code = int(raw)
    if not 1 <= code < MAX:
        raise ValueError("Counter exhausted or out of range")
    return code

def allocate(cwd=None, attempts=8, pause=time.sleep):
    for attempt in range(attempts):
        parent = read_head(cwd)
        code = parse_code(git("show", f"{parent}:version-code.txt", cwd=cwd).stdout) + 1
        blob = git("hash-object", "-w", "--stdin", data=f"{code}\n", cwd=cwd).stdout.strip()
        tree = git("mktree", data=f"100644 blob {blob}\tversion-code.txt\n", cwd=cwd).stdout.strip()
        # A nonce is essential: equal commits would both be accepted as up-to-date.
        commit = git("commit-tree", tree, "-p", parent, "-m",
                     f"Reserve APK versionCode {code} [{uuid.uuid4()}]", cwd=cwd).stdout.strip()
        result = git("push", "origin", f"{commit}:{REF}", check=False, cwd=cwd)
        if result.returncode == 0:
            return code
        if read_head(cwd) == parent:
            raise RuntimeError("Counter push failed without a competing update")
        pause(min(2 ** attempt / 10, 3))
    raise RuntimeError("Counter contention exceeded retry budget")

if __name__ == "__main__":
    print(allocate())
