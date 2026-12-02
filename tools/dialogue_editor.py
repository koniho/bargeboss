#!/usr/bin/env python3
"""Loopback-only authoring UI; fixed paths, optimistic concurrency and bounded backups."""
import argparse, hashlib, json, os, secrets, tempfile, threading, time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import urlparse
import dialogue_catalog as catalog

class Conflict(Exception):pass
class Store:
 def __init__(self,source=catalog.SOURCE,generated=catalog.GENERATED,backups=catalog.ROOT/'out/dialogue-editor/backups'):
  self.source,self.generated,self.backups=Path(source),Path(generated),Path(backups);self.lock=threading.Lock()
 def read(self):
  raw=self.source.read_bytes();return json.loads(raw),hashlib.sha256(raw).hexdigest()
 @staticmethod
 def atomic(path,raw):
  path.parent.mkdir(parents=True,exist_ok=True)
  fd,name=tempfile.mkstemp(prefix='.'+path.name+'.',dir=path.parent)
  try:
   with os.fdopen(fd,'wb') as f:f.write(raw);f.flush();os.fsync(f.fileno())
   os.replace(name,path)
  finally:
   if os.path.exists(name):os.unlink(name)
 def save(self,data,revision):
  java=catalog.generate(data).encode();raw=(json.dumps(data,indent=2,ensure_ascii=False)+'\n').encode()
  with self.lock:
   old,actual=self.read()
   if revision!=actual:raise Conflict('The repository changed since you opened it. Export your draft, reload, then merge your edits.')
   before=self.source.read_bytes();old_java=self.generated.read_bytes() if self.generated.exists() else None
   self.backups.mkdir(parents=True,exist_ok=True);backup=self.backups/(str(time.time_ns())+'.json');backup.write_bytes(before)
   try:self.atomic(self.generated,java);self.atomic(self.source,raw)
   except Exception:
    self.atomic(self.source,before)
    if old_java is not None:self.atomic(self.generated,old_java)
    else:self.generated.unlink(missing_ok=True)
    raise
   for p in sorted(self.backups.glob('*.json'))[:-10]:p.unlink()
   return hashlib.sha256(raw).hexdigest()

class Handler(BaseHTTPRequestHandler):
 def log_message(self,format,*args):pass
 def allowed(self,write=False):
  host=self.headers.get('Host','');expected='127.0.0.1:'+str(self.server.server_port)
  if host!=expected:return False
  origin=self.headers.get('Origin')
  if origin and origin!='http://'+expected:return False
  return not write or secrets.compare_digest(self.headers.get('X-Editor-Token',''),self.server.token)
 def send(self,status,data,kind='application/json; charset=utf-8'):
  if not isinstance(data,bytes):data=json.dumps(data).encode()
  self.send_response(status);self.send_header('Content-Type',kind);self.send_header('Content-Length',str(len(data)));self.send_header('Cache-Control','no-store');self.send_header('X-Content-Type-Options','nosniff');self.send_header('Content-Security-Policy',"default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' blob:; connect-src 'self'; frame-ancestors 'none'");self.end_headers();self.wfile.write(data)
 def do_GET(self):
  if not self.allowed():return self.send(403,{'error':'Loopback editor only'})
  path=urlparse(self.path).path
  if path=='/api/catalog':
   data,revision=self.server.store.read();return self.send(200,dict(data=data,revision=revision,token=self.server.token,events=catalog.EVENTS,speakers={k:v[0] for k,v in catalog.SPEAKERS.items()},locations=catalog.LOCATIONS))
  if path.startswith('/api/portrait/'):
   key=path.rsplit('/',1)[-1]
   files={'instructor':'instructor-portrait-v2.png','gavin':'portrait-gavin-dockmaster-v1.png','chas':'portrait-chas-v1.png','alex':'portrait-alex-v1.png','police':'portrait-police-captain-v1.png'}
   for who in ('mara','otto','june','rico','nell'):files[who]='portrait-'+who+'-harbormaster-v1.png'
   if key not in files:return self.send(404,{'error':'Unknown portrait'})
   return self.send(200,(catalog.ROOT/'assets/sprites'/files[key]).read_bytes(),'image/png')
  files={'/':('index.html','text/html; charset=utf-8'),'/editor.js':('editor.js','text/javascript; charset=utf-8'),'/style.css':('style.css','text/css; charset=utf-8')}
  if path not in files:return self.send(404,{'error':'Not found'})
  filename,kind=files[path];return self.send(200,(catalog.ROOT/'tools/dialogue-editor'/filename).read_bytes(),kind)
 def do_POST(self):
  if not self.allowed(True):return self.send(403,{'error':'Invalid editor token or origin'})
  try:
   length=int(self.headers.get('Content-Length','0'))
   if length<1 or length>1024*1024:raise ValueError('Request exceeds 1 MiB limit')
   if self.headers.get('Content-Type','').split(';')[0]!='application/json':raise ValueError('Expected JSON')
   request=json.loads(self.rfile.read(length));data=request['data'];catalog.validate(data)
   if self.path=='/api/validate':return self.send(200,{'ok':True})
   if self.path=='/api/save':return self.send(200,{'ok':True,'revision':self.server.store.save(data,request.get('revision'))})
   return self.send(404,{'error':'Not found'})
  except Conflict as e:return self.send(409,{'error':str(e)})
  except (ValueError,KeyError,TypeError) as e:return self.send(400,{'error':str(e)})
  except OSError as e:return self.send(500,{'error':'Save failed: '+str(e)})

def server(port=8767,store=None):
 http=ThreadingHTTPServer(('127.0.0.1',port),Handler);http.store=store or Store();http.token=secrets.token_urlsafe(32);return http
if __name__=='__main__':
 ap=argparse.ArgumentParser();ap.add_argument('--port',type=int,default=8767);args=ap.parse_args();http=server(args.port)
 print('Barge Boss dialogue editor: http://127.0.0.1:'+str(http.server_port),flush=True)
 try:http.serve_forever()
 except KeyboardInterrupt:pass
 finally:http.server_close()
