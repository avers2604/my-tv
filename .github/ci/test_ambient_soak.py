import io
import json
import pathlib
import sys
import unittest

sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[2]/"tools"))
import ambient_soak as soak

PACKAGE="io.github.avers2604.mytv"

def mem(pid=123,package=PACKAGE):
    return f"** MEMINFO in pid {pid} [{package}] **\n App Summary\n TOTAL PSS: 10000 TOTAL RSS: 20000 TOTAL SWAP PSS: 0\n"

class AmbientSoakTest(unittest.TestCase):
    def test_exact_process_and_missing_metrics(self):
        self.assertEqual(soak.parse_memory(mem(),123,PACKAGE),{"pss_kib":10000,"rss_kib":20000})
        self.assertIsNone(soak.parse_memory(mem(124),123,PACKAGE))
        self.assertIsNone(soak.parse_memory(mem(package="other.app"),123,PACKAGE))
        self.assertEqual(soak.parse_memory(mem().replace("TOTAL RSS: 20000",""),123,PACKAGE),
                         {"pss_kib":10000,"rss_kib":None})
        self.assertIsNone(soak.parse_memory(mem().replace("10000","-1"),123,PACKAGE))

    def test_pid_changes_during_read_discard_memory(self):
        pids=iter(["123","124"])
        def shell(*args):
            if args[0]=="pidof":return next(pids)
            if args[:2]==("dumpsys","meminfo"):return mem()
            return None
        pid,row=soak.sample(shell,PACKAGE)
        self.assertIsNone(pid)
        self.assertEqual(row["state"],"process_changed_during_sample")
        self.assertIsNone(row["pss_kib"])

    def test_ambiguous_pid_and_missing_device_data(self):
        for value in (None,"","123 456","bad"):
            pid,row=soak.sample(lambda *args:value,PACKAGE)
            self.assertIsNone(pid)
            self.assertEqual(row["state"],"process_unavailable")
            self.assertIsNone(row["rss_kib"])

    def test_stable_sample_and_thermal(self):
        def shell(*args):
            if args[0]=="pidof":return "123"
            if args[:2]==("dumpsys","meminfo"):return mem()
            if args[:2]==("dumpsys","thermalservice"):return "Thermal Status: 3\n"
            return "MemAvailable: 45678 kB\n"
        pid,row=soak.sample(shell,PACKAGE)
        self.assertEqual(pid,123)
        self.assertEqual(row["state"],"ok")
        self.assertEqual(row["thermal_status"],3)
        self.assertEqual(row["available_kib"],45678)
        self.assertNotIn("pid",row)

    def test_24_hour_schedule_and_process_change(self):
        clock=[0]
        output=io.StringIO()
        def sleep(seconds):clock[0]+=seconds
        def shell(*args):
            pid=123 if clock[0]<43200 else 456
            if args[0]=="pidof":return str(pid)
            if args[:2]==("dumpsys","meminfo"):return mem(pid)
            return None
        soak.run(shell,PACKAGE,1440,60,output,now=lambda:clock[0],sleep=sleep)
        rows=[json.loads(line) for line in output.getvalue().splitlines()]
        samples=[row for row in rows if row["type"]=="sample"]
        self.assertEqual(len(samples),1441)
        self.assertEqual(samples[-1]["elapsed_s"],86400)
        self.assertEqual(sum(row["observed_process_change"] is True for row in samples),1)
        self.assertEqual(rows[-1]["acceptance"],"NOT_EVALUATED")
        self.assertNotIn("pid",samples[-1])

    def test_slow_sample_does_not_catch_up_in_bursts(self):
        clock=[0]
        output=io.StringIO()
        def shell(*args):
            if args[0]=="pidof":clock[0]+=40
            return None
        soak.run(shell,PACKAGE,30,30,output,now=lambda:clock[0],
                 sleep=lambda seconds:clock.__setitem__(0,clock[0]+seconds))
        samples=[json.loads(line) for line in output.getvalue().splitlines() if '"type": "sample"' in line]
        self.assertGreater(len(samples),1)
        self.assertTrue(all(b["elapsed_s"]-a["elapsed_s"]>=30 for a,b in zip(samples,samples[1:])))
