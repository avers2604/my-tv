import importlib.util
import pathlib
import unittest

path = pathlib.Path(__file__).resolve().parents[2] / "tools" / "measure_startup.py"
spec = importlib.util.spec_from_file_location("measure_startup", path)
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)

class StartupParserTest(unittest.TestCase):
    def test_valid(self):
        self.assertEqual(1250, module.parse_start("Status: ok\nLaunchState: COLD\nTotalTime: 1250\nWaitTime: 1300\n"))
        self.assertEqual(400, module.parse_start("Status: ok\nTotalTime: 400\n"))
    def test_reject_invalid(self):
        for value in ("Status: timeout\nTotalTime: 1", "Status: ok\nTotalTime: 0",
                      "Status: ok\nTotalTime: -2", "Status: ok\nTotalTime: 100\nLaunchState: HOT",
                      "Warning: Activity not started\nStatus: ok\nTotalTime: 100",
                      "Status: ok\nWaitTime: 200"):
            with self.subTest(value=value), self.assertRaises(ValueError):
                module.parse_start(value)
