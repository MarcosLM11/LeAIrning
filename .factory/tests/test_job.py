"""Pasos 1 y 2: un solo directorio de jobs y `job resume`."""
import unittest

from fixture import Sandbox, sh


class JobTest(unittest.TestCase):
    def setUp(self):
        self.s = Sandbox()

    def tearDown(self):
        self.s.close()

    def test_job_desde_worktree_escribe_en_el_checkout_principal(self):
        wt = self.s.worktree(999)
        jid = self.s.job("new", "999", "low", cwd=wt).stdout.strip()
        self.assertTrue((self.s.root / ".factory/jobs" / jid / "job.json").is_file())
        self.assertFalse((wt / ".factory/jobs" / jid).exists())
        self.assertEqual(self.s.job("dir", jid, cwd=wt).stdout.strip(), str(self.s.root / ".factory/jobs" / jid))
        self.assertEqual(self.s.git("status", "--porcelain"), "")

    def test_gate_escribe_el_log_en_la_carpeta_del_job(self):
        wt = self.s.worktree(7)
        jid = self.s.job("new", "7", "low", cwd=wt).stdout.strip()
        for st in ("spec", "build", "gate"):
            self.s.job("move", jid, st, cwd=wt)
        env = dict(self.s.env, FACTORY_CHECK_CMD="echo checks-ok")
        sh(str(wt / ".factory/bin/gate"), jid, cwd=wt, env=env)
        log = self.s.root / ".factory/jobs" / jid / "logs/gate-1.txt"
        self.assertIn("checks-ok", log.read_text())
        self.assertEqual(self.s.read_job(jid)["gate"][-1]["status"], "pass")

    def test_resume_desde_review_vuelve_a_build_con_una_ronda_mas(self):
        jid = self.s.blocked_in_review(1)
        self.s.job("resume", jid, "prueba con otro enfoque")
        j = self.s.read_job(jid)
        self.assertEqual(j["stage"], "build")
        self.assertEqual(j["round"], 2)
        self.assertIsNone(j["needs_human"])
        self.assertEqual(j["notes"][-1]["text"], "prueba con otro enfoque")
        self.assertEqual(j["notes"][-1]["round"], 2)

    def test_resume_tras_max_rondas_concede_otra(self):
        jid = self.s.job("new", "2", "low").stdout.strip()
        for st in ("spec", "build", "gate"):
            self.s.job("move", jid, st)
        for _ in range(3):
            self.s.job("gate", jid, "fail")
            self.s.job("move", jid, "build")
            if self.s.read_job(jid)["stage"] == "needs_human":
                break
            self.s.job("move", jid, "gate")
        self.assertEqual(self.s.read_job(jid)["needs_human"], "máx. rondas")
        self.s.job("resume", jid, "una más")
        j = self.s.read_job(jid)
        self.assertEqual((j["stage"], j["round"]), ("build", 4))

    def test_resume_desde_aclaracion_vuelve_a_intake(self):
        jid = self.s.job("new", "3", "low").stdout.strip()
        self.s.job("move", jid, "needs_clarification")
        self.s.job("resume", jid, "el alcance es solo el login")
        self.assertEqual(self.s.read_job(jid)["stage"], "intake")

    def test_resume_falla_si_no_esta_bloqueado_o_sin_texto(self):
        jid = self.s.job("new", "4", "low").stdout.strip()
        self.assertNotEqual(self.s.job("resume", jid, "x", check=False).returncode, 0)
        jid2 = self.s.blocked_in_review(5)
        self.assertNotEqual(self.s.job("resume", jid2, check=False).returncode, 0)
        self.assertEqual(self.s.read_job(jid2)["stage"], "needs_human")


if __name__ == "__main__":
    unittest.main()
