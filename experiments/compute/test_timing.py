import io
import unittest
from compare_timing import CASES,SAMPLES,parse,summary

def fixture(ns=100,checksum=42):
    return "case,sample,ns,checksum\n"+"".join(
        f"{case},{i},{ns},{checksum}\n" for case in CASES for i in range(SAMPLES))

class TimingTest(unittest.TestCase):
    def test_comparison(self):
        report=summary(parse(io.StringIO(fixture())),parse(io.StringIO(fixture(80))))
        self.assertEqual(len(CASES),len(report["results"]))
        self.assertEqual(20,report["results"][0]["rust_median_reduction_pct"])
    def test_checksum_difference(self):
        with self.assertRaises(ValueError):
            summary(parse(io.StringIO(fixture())),parse(io.StringIO(fixture(checksum=43))))
    def test_incomplete_or_duplicate(self):
        data=fixture()
        for value in (data.rsplit("\n",2)[0]+"\n",data+data.splitlines()[1]+"\n",fixture(0)):
            with self.assertRaises(ValueError):
                parse(io.StringIO(value))
