import unittest
from dependency_fingerprint import fingerprint, verify

def evidence():
    row=dict(group='g',name='lib',version='1',file='lib.jar',sha256='a'*64)
    return {'schema':1,'module':':app','binaries':[row,dict(row,configuration='releaseCompileClasspath')],
            'poms':[dict(row,file='lib.pom',sha256='b'*64)]}

class FingerprintTest(unittest.TestCase):
    def test_order_and_duplicates_invariant(self):
        data=evidence(); original=fingerprint(data)
        data['binaries'].reverse();data['binaries'].append(data['binaries'][0].copy())
        self.assertEqual(original,fingerprint(data)); self.assertEqual(2,original['records'])
    def test_changed_hash_fails(self):
        data=evidence(); baseline=fingerprint(data); data['poms'][0]['sha256']='c'*64
        with self.assertRaises(ValueError): verify(data,baseline)
    def test_missing_artifact_fails(self):
        data=evidence(); baseline=fingerprint(data);data['binaries']=[]
        with self.assertRaises(ValueError):verify(data,baseline)
    def test_missing_digest_fails(self):
        data=evidence();del data['poms'][0]['sha256']
        with self.assertRaises(ValueError):fingerprint(data)
