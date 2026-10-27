import sys, unittest
sys.path.insert(0, r"C:\Projects\FantestAutoDiag-CP014-clean\tools")
from topdon_capture import extract
class CaptureTests(unittest.TestCase):
 def test_extract(self):
  xml='<hierarchy><node text="$7E8 Coolant"/><node text="195.8 °F"/><node text="$7E9 DTCs"/><node text="0"/></hierarchy>'
  self.assertEqual(extract(xml),[("$7E8","Coolant","195.8","°F"),("$7E9","DTCs","0","")])
 def test_reject_unpaired(self):
  self.assertEqual(extract('<hierarchy><node text="$7E8 Coolant"/></hierarchy>'),[])
if __name__=="__main__": unittest.main()

