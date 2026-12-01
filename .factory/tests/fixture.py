"""Repo git temporal con la factory copiada, más `gh` y `claude` falsos. Nada toca el repo real."""
import json
import os
import shutil
import socket
import stat
import subprocess
import tempfile
import time
import urllib.error
import urllib.request
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]

FAKE_GH = r'''#!/usr/bin/env python3
import json, sys
from pathlib import Path
ctl = Path(__file__).resolve().parent
a = sys.argv[1:]
if (ctl / "gh-fail").exists():
    sys.exit("gh: sin red")
if a[:2] == ["issue", "list"]:
    print((ctl / "issues.json").read_text())
elif a[:1] == ["api"]:
    n = int(a[1].rsplit("/", 1)[1])
    print(json.dumps({"number": n, "title": "Issue %d" % n, "labels": [{"name": "factory"}],
                      "html_url": "https://github.com/o/r/issues/%d" % n, "body_html": "<p>Cuerpo %d</p>" % n}))
elif a[:2] == ["pr", "diff"]:
    print("diff --git a/pr.txt b/pr.txt\n+desde gh pr diff " + a[2])
else:
    sys.exit("gh falso: " + " ".join(a))
'''

# Guarda argumentos y prompt; si existe claude-sleep, lanza un hijo y espera (para probar stop).
FAKE_CLAUDE = r'''#!/usr/bin/env python3
import json, os, subprocess, sys
from pathlib import Path
ctl = Path(__file__).resolve().parent
prompt = sys.stdin.read()
with (ctl / "claude-calls.jsonl").open("a") as f:
    f.write(json.dumps({"argv": sys.argv[1:], "cwd": os.getcwd(), "prompt": prompt}) + "\n")
print(json.dumps({"type": "system", "subtype": "init", "model": "fake"}), flush=True)
print(json.dumps({"type": "assistant", "message": {"content": [{"type": "text", "text": "trabajando"}]}}), flush=True)
if (ctl / "claude-sleep").exists():
    subprocess.call(["sleep", "60"])
print(json.dumps({"type": "result", "subtype": "success", "total_cost_usd": 0.25, "duration_ms": 4000, "result": "hecho"}), flush=True)
'''


def sh(*cmd, cwd, env=None, check=True):
    r = subprocess.run(cmd, cwd=cwd, env=env, capture_output=True, text=True)
    if check and r.returncode:
        raise AssertionError("%s -> %s\n%s%s" % (cmd, r.returncode, r.stdout, r.stderr))
    return r


class Sandbox:
    def __init__(self):
        self.tmp = Path(tempfile.mkdtemp(prefix="factory-test-")).resolve()
        self.root = self.tmp / "repo"
        self.fake = self.tmp / "fakebin"
        self.fake.mkdir()
        bin_ = self.root / ".factory" / "bin"
        bin_.mkdir(parents=True)
        (self.root / ".factory" / "jobs").mkdir()
        for f in ("job", "gate", "checks.sh", "dashboard", "dashboard.html"):
            if (REPO / ".factory/bin" / f).exists():
                shutil.copy2(REPO / ".factory/bin" / f, bin_ / f)
        shutil.copy2(REPO / ".gitignore", self.root / ".gitignore")
        gi = self.root / ".gitignore"
        gi.write_text(gi.read_text() + "secreto.txt\n.worktrees/\n")  # el repo real ignora .worktrees fuera de git
        (self.root / "README.md").write_text("hola\n")
        self.git("init", "-q", "-b", "main")
        self.git("add", ".")
        self.git("-c", "user.name=t", "-c", "user.email=t@t", "commit", "-qm", "init")
        for name, body in (("gh", FAKE_GH), ("claude", FAKE_CLAUDE)):
            p = self.fake / name
            p.write_text(body)
            p.chmod(p.stat().st_mode | stat.S_IEXEC)
        self.issues([])
        self.env = dict(os.environ, PATH="%s:%s" % (self.fake, os.environ["PATH"]))
        self.env.pop("FACTORY_MAX_ROUNDS", None)
        self.proc = None

    def git(self, *a, cwd=None):
        return sh("git", *a, cwd=cwd or self.root).stdout

    def issues(self, items):
        (self.fake / "issues.json").write_text(json.dumps(items))

    def job(self, *a, cwd=None, check=True):
        bin_ = Path(cwd or self.root) / ".factory/bin/job"
        return sh(str(bin_), *a, cwd=cwd or self.root, env=self.env, check=check)

    def read_job(self, jid):
        return json.loads((self.root / ".factory/jobs" / jid / "job.json").read_text())

    def blocked_in_review(self, issue):
        """Job en needs_human desde review (gate en verde)."""
        jid = self.job("new", str(issue), "low").stdout.strip()
        for st in ("spec", "build", "gate"):
            self.job("move", jid, st)
        self.job("gate", jid, "pass")
        self.job("move", jid, "review")
        self.job("move", jid, "needs_human", "el revisor no se decide")
        return jid

    def worktree(self, issue, slug="x"):
        wt = self.root / ".worktrees" / ("%s-%s" % (issue, slug))
        self.git("worktree", "add", "-q", str(wt), "-b", "feat/%s-%s" % (issue, slug), "main")
        return wt

    # --- servidor ---
    def start(self):
        s = socket.socket()
        s.bind(("127.0.0.1", 0))
        self.port = s.getsockname()[1]
        s.close()
        self.proc = subprocess.Popen([str(self.root / ".factory/bin/dashboard"), "--port", str(self.port)],
                                     cwd=self.root, env=self.env, stdout=subprocess.DEVNULL, stderr=subprocess.PIPE)
        for _ in range(100):
            try:
                self.get("/api/state")
                return
            except (OSError, urllib.error.URLError):
                if self.proc.poll() is not None:
                    raise AssertionError("dashboard no arranca: " + self.proc.stderr.read().decode())
                time.sleep(0.1)
        raise AssertionError("dashboard no responde")

    def request(self, path, method="GET", body=None, headers=None):
        h = {"Host": "127.0.0.1:%d" % self.port}
        if body is not None:
            h.update({"Origin": "http://127.0.0.1:%d" % self.port, "Content-Type": "application/json"})
        h.update(headers or {})
        data = None if body is None else json.dumps(body).encode()
        req = urllib.request.Request("http://127.0.0.1:%d%s" % (self.port, path), data=data, method=method, headers=h)
        try:
            with urllib.request.urlopen(req, timeout=20) as r:
                return r.status, dict(r.headers), r.read().decode()
        except urllib.error.HTTPError as e:
            return e.code, dict(e.headers), e.read().decode()

    def get(self, path, **kw):
        return self.request(path, **kw)

    def get_json(self, path):
        code, _, body = self.get(path)
        assert code == 200, (code, body)
        return json.loads(body)

    def wait(self, cond, timeout=15):
        end = time.time() + timeout
        while time.time() < end:
            v = cond()
            if v:
                return v
            time.sleep(0.1)
        raise AssertionError("timeout esperando condición")

    def close(self):
        if self.proc:
            self.proc.terminate()
            self.proc.wait(5)
            self.proc.stderr.close()
        shutil.rmtree(self.tmp, ignore_errors=True)
