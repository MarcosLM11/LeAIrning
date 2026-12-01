"""Pasos 3 a 5: servidor del dashboard con repo temporal, `gh` y `claude` falsos."""
import json
import re
import unittest

from fixture import REPO, Sandbox

ISSUES = [
    {"number": 1, "title": "Login", "labels": [{"name": "factory"}], "url": "https://github.com/o/r/issues/1"},
    {"number": 2, "title": "Cuadernos", "labels": [{"name": "factory"}, {"name": "blocked"}], "url": "u2"},
    {"number": 3, "title": "Fuentes", "labels": [{"name": "factory"}], "url": "u3"},
]


class DashboardTest(unittest.TestCase):
    def setUp(self):
        self.s = Sandbox()
        self.s.issues(ISSUES)

    def tearDown(self):
        if self.s.proc:
            for jid in self.running:
                self.s.request("/api/jobs/%s/stop" % jid, "POST", {})
        self.s.close()

    running = ()

    def test_estado_jobs_y_backlog(self):
        a = self.s.job("new", "1", "high").stdout.strip()
        b = self.s.blocked_in_review(9)
        self.s.start()
        st = self.s.get_json("/api/state")
        self.assertIsNone(st["warning"])
        jobs = {j["id"]: j for j in st["jobs"]}
        self.assertEqual(jobs[a]["title"], "Login")
        self.assertEqual(jobs[a]["column"], "intake")
        self.assertEqual(jobs[b]["column"], "review")
        self.assertEqual(jobs[b]["needs_human"], "el revisor no se decide")
        self.assertEqual(jobs[b]["title"], "Issue 9")  # no está en la lista abierta: gh api
        backlog = {i["number"]: i for i in st["backlog"]}
        self.assertEqual(sorted(backlog), [2, 3])
        self.assertTrue(backlog[2]["blocked"])
        self.assertFalse(backlog[3]["blocked"])

    def test_gh_caido_muestra_jobs_y_aviso(self):
        (self.s.fake / "gh-fail").write_text("")
        jid = self.s.job("new", "1", "low").stdout.strip()
        self.s.start()
        st = self.s.get_json("/api/state")
        self.assertTrue(st["warning"])
        self.assertEqual([j["id"] for j in st["jobs"]], [jid])

    def test_issue_devuelve_body_html(self):
        self.s.start()
        i = self.s.get_json("/api/issues/3")
        self.assertEqual(i["body_html"], "<p>Cuerpo 3</p>")
        self.assertEqual(i["labels"], ["factory"])
        self.assertEqual(self.s.get("/api/issues/abc")[0], 404)

    def test_diff_con_commits_cambios_sin_commit_y_fichero_nuevo(self):
        jid = self.s.job("new", "1", "low").stdout.strip()
        wt = self.s.worktree(1, "login")
        (wt / "README.md").write_text("hola\ncommit\n")
        self.s.git("-c", "user.name=t", "-c", "user.email=t@t", "commit", "-qam", "c", cwd=wt)
        (wt / "README.md").write_text("hola\ncommit\nsin commit\n")
        (wt / "nuevo.txt").write_text("fichero nuevo\n")
        (wt / "secreto.txt").write_text("no debe salir\n")
        self.s.start()
        d = self.s.get_json("/api/jobs/%s/diff" % jid)
        self.assertIn("+commit", d["text"])
        self.assertIn("+sin commit", d["text"])
        self.assertIn("+fichero nuevo", d["text"])
        self.assertNotIn("no debe salir", d["text"])
        self.assertFalse(d["truncated"])

    def test_diff_sin_worktree_usa_la_rama_y_sin_rama_gh(self):
        jid = self.s.job("new", "1", "low").stdout.strip()
        wt = self.s.worktree(1, "login")
        (wt / "a.txt").write_text("en la rama\n")
        self.s.git("add", "a.txt", cwd=wt)
        self.s.git("-c", "user.name=t", "-c", "user.email=t@t", "commit", "-qm", "c", cwd=wt)
        self.s.git("worktree", "remove", str(wt))
        jid2 = self.s.job("new", "2", "low").stdout.strip()
        self.s.job("pr", jid2, "42", "https://github.com/o/r/pull/42")
        self.s.start()
        self.assertIn("+en la rama", self.s.get_json("/api/jobs/%s/diff" % jid)["text"])
        self.assertIn("desde gh pr diff 42", self.s.get_json("/api/jobs/%s/diff" % jid2)["text"])

    def test_id_invalido_404(self):
        self.s.start()
        for path in ("/api/jobs/../../etc", "/api/jobs/2026-01-01-0001", "/api/jobs/x/diff", "/nada"):
            self.assertEqual(self.s.get(path)[0], 404, path)

    def test_review_fuera_del_job_rechazada(self):
        jid = self.s.job("new", "1", "low").stdout.strip()
        for st in ("spec", "build", "gate"):
            self.s.job("move", jid, st)
        self.s.job("gate", jid, "pass")
        self.s.job("move", jid, "review")
        jdir = self.s.root / ".factory/jobs" / jid
        (jdir / "reviews/qa.md").write_text("todo bien")
        (self.s.tmp / "fuera.md").write_text("SECRETO-FUERA")
        self.s.job("review", jid, "qa", "pass", "reviews/qa.md")
        self.s.job("review", jid, "sec", "pass", "../../../../fuera.md")
        self.s.job("review", jid, "abs", "pass", str(self.s.tmp / "fuera.md"))
        self.s.start()
        code, _, body = self.s.get("/api/jobs/%s" % jid)
        self.assertEqual(code, 200)
        self.assertNotIn("SECRETO-FUERA", body)
        reviews = {r["role"]: r for r in json.loads(body)["reviews"]}
        self.assertEqual(reviews["qa"]["content"], "todo bien")
        self.assertIsNone(reviews["sec"]["content"])
        self.assertIsNone(reviews["abs"]["content"])

    def test_detalle_con_log_del_gate(self):
        jid = self.s.job("new", "1", "low").stdout.strip()
        for st in ("spec", "build", "gate"):
            self.s.job("move", jid, st)
        (self.s.root / ".factory/jobs" / jid / "logs/gate-1.txt").write_text("linea\n" * 300 + "FALLO FINAL\n")
        self.s.job("gate", jid, "fail", "logs/gate-1.txt")
        self.s.job("move", jid, "needs_human", "tests rojos")
        self.s.start()
        d = self.s.get_json("/api/jobs/%s" % jid)
        self.assertEqual(d["job"]["needs_human"], "tests rojos")
        self.assertTrue(d["gate_log"].endswith("FALLO FINAL\n"))
        self.assertLess(d["gate_log"].count("\n"), 300)
        self.assertFalse(d["agent"]["running"])

    # --- Paso 4 ---
    def test_resume_lanza_el_agente_y_suma_el_coste(self):
        jid = self.s.blocked_in_review(1)
        wt = self.s.worktree(1, "login")
        self.s.start()
        code, _, body = self.s.request("/api/jobs/%s/resume" % jid, "POST", {"text": "usa la clase existente"})
        self.assertEqual(code, 202, body)
        self.s.wait(lambda: self.s.read_job(jid)["cost"]["usd"] == 0.25)
        j = self.s.read_job(jid)
        self.assertEqual((j["stage"], j["round"], j["cost"]["seconds"]), ("build", 2, 4))
        call = json.loads((self.s.fake / "claude-calls.jsonl").read_text().splitlines()[-1])
        self.assertEqual(call["cwd"], str(wt))
        self.assertIn("usa la clase existente", call["prompt"])
        self.assertIn(jid, call["prompt"])
        self.assertIn("el revisor no se decide", call["prompt"])
        self.assertEqual(call["argv"][call["argv"].index("--agent") + 1], "builder")
        self.assertIn("--max-budget-usd", call["argv"])
        d = self.s.wait(lambda: (lambda d: d if not d["agent"]["running"] else None)(self.s.get_json("/api/jobs/" + jid)))
        self.assertTrue(any("trabajando" in e["text"] for e in d["agent"]["log"]))

    def test_intake_se_lanza_en_la_raiz(self):
        jid = self.s.job("new", "3", "low").stdout.strip()
        self.s.job("move", jid, "needs_clarification")
        self.s.start()
        self.assertEqual(self.s.request("/api/jobs/%s/resume" % jid, "POST", {"text": "solo backend"})[0], 202)
        self.s.wait(lambda: (self.s.fake / "claude-calls.jsonl").exists())
        call = json.loads((self.s.fake / "claude-calls.jsonl").read_text().splitlines()[-1])
        self.assertEqual(call["cwd"], str(self.s.root))
        self.assertEqual(call["argv"][call["argv"].index("--agent") + 1], "intake")

    def test_sin_worktree_no_toca_el_job(self):
        jid = self.s.blocked_in_review(1)
        self.s.start()
        code, _, _ = self.s.request("/api/jobs/%s/resume" % jid, "POST", {"text": "x"})
        self.assertEqual(code, 409)
        self.assertEqual(self.s.read_job(jid)["stage"], "needs_human")

    def test_segundo_agente_409_y_stop(self):
        (self.s.fake / "claude-sleep").write_text("")
        jid = self.s.blocked_in_review(1)
        self.s.worktree(1, "login")
        self.s.start()
        self.running = (jid,)
        self.assertEqual(self.s.request("/api/jobs/%s/resume" % jid, "POST", {"text": "uno"})[0], 202)
        self.s.wait(lambda: self.s.get_json("/api/jobs/" + jid)["agent"]["running"])
        self.s.job("move", jid, "needs_human", "otra vez")
        self.assertEqual(self.s.request("/api/jobs/%s/resume" % jid, "POST", {"text": "dos"})[0], 409)
        self.assertEqual(self.s.read_job(jid)["stage"], "needs_human")
        self.assertEqual(self.s.request("/api/jobs/%s/stop" % jid, "POST", {})[0], 200)
        self.s.wait(lambda: not self.s.get_json("/api/jobs/" + jid)["agent"]["running"])
        self.assertFalse((self.s.root / ".factory/jobs" / jid / "logs/agent.pid").exists())

    def test_host_origin_y_content_type(self):
        jid = self.s.blocked_in_review(1)
        self.s.worktree(1, "login")
        self.s.start()
        url = "/api/jobs/%s/resume" % jid
        self.assertEqual(self.s.request(url, "POST", {"text": "x"}, {"Origin": "https://malo.example"})[0], 403)
        self.assertEqual(self.s.request(url, "POST", {"text": "x"}, {"Host": "malo.example"})[0], 403)
        self.assertEqual(self.s.request("/api/state", headers={"Host": "malo.example:80"})[0], 403)
        self.assertEqual(self.s.request(url, "POST", {"text": "x"}, {"Content-Type": "text/plain"})[0], 415)
        self.assertEqual(self.s.request(url, "POST", {"text": "x"}, {"Origin": ""})[0], 403)
        self.assertEqual(self.s.request(url, "POST", {"text": "  "})[0], 400)
        self.assertEqual(self.s.read_job(jid)["stage"], "needs_human")
        self.assertFalse((self.s.fake / "claude-calls.jsonl").exists())

    # --- Paso 5 ---
    def test_html_con_csp_y_nonce(self):
        self.s.start()
        code, headers, body = self.s.get("/")
        self.assertEqual(code, 200)
        csp = headers["Content-Security-Policy"]
        nonce = re.search(r"script-src 'nonce-([^']+)'", csp).group(1)
        self.assertIn('<script nonce="%s">' % nonce, body)
        self.assertIn("default-src 'none'", csp)
        self.assertNotEqual(nonce, re.search(r"'nonce-([^']+)'", self.s.get("/")[1]["Content-Security-Policy"]).group(1))

    def test_html_sin_tema_oscuro_ni_recursos_externos(self):
        html = (REPO / ".factory/bin/dashboard.html").read_text()
        self.assertNotIn("prefers-color-scheme", html)
        self.assertIsNone(re.search(r"<link[^>]+http|@import|url\(\s*['\"]?http", html))
        self.assertIn('id="island"', html)
        self.assertIn("prefers-reduced-motion", html)
        self.assertFalse((REPO / ".factory/dashboard.html").exists())


if __name__ == "__main__":
    unittest.main()
