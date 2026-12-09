#!/usr/bin/env python3
import copy, json, tempfile, threading, unittest, urllib.request, urllib.error
from pathlib import Path
import dialogue_catalog as c
import dialogue_editor as editor
class CatalogTest(unittest.TestCase):
 def setUp(self):self.data=json.loads(c.SOURCE.read_text())
 def bad(self,change):
  d=copy.deepcopy(self.data);change(d)
  with self.assertRaises((ValueError,TypeError)):c.validate(d)
 def test_valid_export(self):self.assertEqual(c.generate(self.data),c.GENERATED.read_text())
 def test_invalid_fields(self):
  for field,value in [('id','../bad'),('event','missing.event'),('speaker','unknown'),('locations',['invalid']),('enabled','yes'),('title',''),('cooldown_seconds',-1),('expires_seconds',999),('body','BAD {unknown}')]:
   with self.subTest(field=field):self.bad(lambda d:d['entries'][0].__setitem__(field,value))
  self.bad(lambda d:d['entries'].append(copy.deepcopy(d['entries'][0])))
  self.bad(lambda d:next(e for e in d['entries'] if e['id']=='training.driving')['choices'].pop())
  self.bad(lambda d:next(e for e in d['entries'] if e['id']=='training.driving')['choices'][0].__setitem__('next','other'))
  self.bad(lambda d:next(e for e in d['entries'] if e['id']=='example.tow')['choices'][0].__setitem__('next','missing'))
 def test_wake_dispatch_contract(self):
  e=next(e for e in self.data['entries'] if e['event']=='montrose.wake_patrol')
  self.assertEqual(e['speaker'],'gavin');self.assertEqual(len(e['choices']),1)
  e['choices'].append({'text':'WRONG SECOND ACTION','next':''})
  with self.assertRaisesRegex(ValueError,'replies'):c.validate(self.data)
  e['choices'].pop();e['speaker']='instructor'
  with self.assertRaisesRegex(ValueError,'speaker'):c.validate(self.data)
 def test_adrift_dispatch_contract(self):
  e=next(e for e in self.data['entries'] if e['event']=='montrose.loose_boats')
  self.assertEqual(e['speaker'],'gavin');self.assertEqual(len(e['choices']),1)
  e['choices'].append({'text':'WRONG SECOND ACTION','next':''})
  with self.assertRaisesRegex(ValueError,'replies'):c.validate(self.data)
 def test_graph_validation(self):
  d=copy.deepcopy(self.data);root=next(e for e in d['entries'] if e['id']=='example.tow');root['enabled']=True
  a=copy.deepcopy(root);a.update(id='follow.a',event='',choices=[{'text':'Continue','next':'follow.b'}])
  b=copy.deepcopy(a);b.update(id='follow.b',choices=[{'text':'Done','next':''}]);d['entries'] += [a,b];root['choices'][0]['next']='follow.a'
  c.validate(d);b['choices'][0]['next']='follow.a'
  with self.assertRaisesRegex(ValueError,'cycle'):c.validate(d)
  b['choices'][0]['next']='';a['enabled']=False
  with self.assertRaisesRegex(ValueError,'disabled'):c.validate(d)
 def test_java_escaping(self):
  self.data['entries'][0]['body']='He said "copy" \\ safely.'
  java=c.generate(self.data);self.assertIn('\\"copy\\"',java);self.assertIn('\\\\ safely.',java)
 def test_optimistic_save_and_bounded_backups(self):
  with tempfile.TemporaryDirectory() as d:
   p=Path(d);source=p/'data.json';generated=p/'Data.java';source.write_text(json.dumps(self.data));generated.write_text(c.generate(self.data));store=editor.Store(source,generated,p/'backups');_,rev=store.read();old=rev
   for i in range(12):self.data['entries'][0]['title']='WELCOME '+str(i);rev=store.save(self.data,rev)
   self.assertEqual(len(list((p/'backups').glob('*.json'))),10);self.assertEqual(generated.read_text(),c.generate(self.data))
   before=source.read_bytes()
   with self.assertRaises(editor.Conflict):store.save(self.data,old)
   self.assertEqual(source.read_bytes(),before)
 def test_rollback(self):
  with tempfile.TemporaryDirectory() as d:
   p=Path(d);s=p/'data.json';j=p/'Data.java';s.write_text(json.dumps(self.data));j.write_text(c.generate(self.data));store=editor.Store(s,j,p/'backups');_,revision=store.read();old_s=s.read_bytes();old_j=j.read_bytes();original=store.atomic;failed=False
   def fail_once(path,raw):
    nonlocal failed
    if path==s and not failed:failed=True;raise OSError('simulated disk error')
    original(path,raw)
   store.atomic=fail_once;self.data['entries'][0]['title']='CHANGED'
   with self.assertRaises(OSError):store.save(self.data,revision)
   self.assertEqual(s.read_bytes(),old_s);self.assertEqual(j.read_bytes(),old_j)
 def test_http_security(self):
  with tempfile.TemporaryDirectory() as d:
   p=Path(d);s=p/'data.json';j=p/'Data.java';s.write_text(json.dumps(self.data));j.write_text(c.generate(self.data));http=editor.server(0,editor.Store(s,j,p/'backups'));thread=threading.Thread(target=http.serve_forever,daemon=True);thread.start();base='http://127.0.0.1:'+str(http.server_port)
   def request(path,data=None,headers=None):
    payload=None if data is None else json.dumps(data).encode();return urllib.request.urlopen(urllib.request.Request(base+path,data=payload,headers=headers or {}),timeout=5)
   try:
    session=json.load(request('/api/catalog'));self.assertIn('token',session)
    with self.assertRaises(urllib.error.HTTPError) as failure:request('/api/save',{'data':self.data,'revision':session['revision']},{'Content-Type':'application/json'})
    self.assertEqual(failure.exception.code,403);failure.exception.close()
    headers={'Content-Type':'application/json','X-Editor-Token':session['token'],'Origin':'https://untrusted.example'}
    with self.assertRaises(urllib.error.HTTPError) as failure:request('/api/save',{'data':self.data,'revision':session['revision']},headers)
    self.assertEqual(failure.exception.code,403);failure.exception.close()
    headers['Origin']=base;self.assertTrue(json.load(request('/api/save',{'data':self.data,'revision':session['revision']},headers))['ok'])
    with self.assertRaises(urllib.error.HTTPError) as failure:request('/../../AGENTS.md')
    self.assertEqual(failure.exception.code,404);failure.exception.close()
    with self.assertRaises(urllib.error.HTTPError) as failure:request('/api/catalog',headers={'Host':'evil.example'})
    self.assertEqual(failure.exception.code,403);failure.exception.close()
   finally:http.shutdown();http.server_close();thread.join()
if __name__=='__main__':unittest.main()
