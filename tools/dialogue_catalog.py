#!/usr/bin/env python3
"""Dialogue schema and deterministic shared-Java export. No runtime platform parser."""
import argparse, json, re
from pathlib import Path
ROOT=Path(__file__).resolve().parent.parent
SOURCE=ROOT/'assets/dialogue/dialogue.json'
GENERATED=ROOT/'core/com/bargeboss/game/DialogueScript.java'
LOCATIONS=['calumet','montrose','indiana','chicago','tag','islands','training']
EVENTS={
 **{('islands.'+key):{'label':'Island '+key+' dispatch','mode':'override','description':'Nell owns this mission briefing. One acknowledgement starts the countdown.','locations':['islands']} for key in ('race','showdown','slalom','courier','cove','rescue','rematch','sweep')},
 'montrose.fireworks':{'label':'Two-barge fireworks dispatch','mode':'override','description':'Lighthouse pickups and a timed scored show. One acknowledgement.','locations':['montrose']},
 'title.tug.request':{'label':'Title tug relief request','mode':'copy','description':'Incoming tug announces itself before the line releases.','locations':LOCATIONS},
 'title.tug.takeover':{'label':'Title tug takeover','mode':'copy','description':'Nonmodal source-tug caption when it reaches the convoy.','locations':LOCATIONS},
 'title.tug.released':{'label':'Title tug falls back','mode':'copy','description':'Nonmodal outgoing tug acknowledgement.','locations':LOCATIONS},
 'montrose.loose_boats':{'label':'Boats adrift dispatch','mode':'override','description':'Four tow returns followed by searchlight identification. One acknowledgement.','locations':['montrose']},
 'montrose.loose_boats.complete':{'label':'Boats adrift debrief','mode':'copy','description':'Completed towing and searchlight identification.','locations':['montrose']},
 'montrose.loose_boats.search':{'label':'Boats adrift search instructions','mode':'copy','description':'Nonmodal instruction after all four boats are secured.','locations':['montrose']},
 'montrose.wake_patrol':{'label':'Montrose beach wake patrol','mode':'override','description':'Mission dispatch with one acknowledgement; the mission owns progression.','locations':['montrose']},
 'harbor.welcome':{'label':'Harbor arrival welcome','mode':'copy','description':'Existing harbor-master greeting; no gameplay interruption. Montrose keeps its mission-owned arrival.','locations':['calumet','indiana','chicago','tag','islands']},
 'instructor.driving_question':{'label':'Instructor: do you know how to drive?','mode':'override','description':'Three existing choices: first lesson, refresher, experienced. Keep their meaning/order.','locations':['training']},
 'tow.connected':{'label':'Towline successfully connected','mode':'event','description':'After a successful connection. Waits for released controls and a free conversation slot.','locations':LOCATIONS[:6]},
 'cargo.delivered':{'label':'Cargo finishes unloading','mode':'event','description':'After a newly completed unloading operation; expires if its job is no longer current.','locations':LOCATIONS[:6]},
 'tug.damaged':{'label':'Tug takes hull damage','mode':'event','description':'After a damaging impact, with per-message cooldown and event coalescing.','locations':LOCATIONS[:6]},
 '':{'label':'Follow-up (no event trigger)','mode':'followup','description':'Reached by selecting a reply in another message.','locations':LOCATIONS}}
SPEAKERS={
 'host':('Local harbor master','DOCKMASTER',None),
 'instructor':('INSTRUCTOR','TEACHER','INSTRUCTOR_PORTRAIT'),
 'gavin':('GAVIN','DOCKMASTER','GAVIN_PORTRAIT'), 'chas':('CHAS','CREW','CHAS_PORTRAIT'),
 'alex':('ALEX','CREW','ALEX_PORTRAIT'), 'police':('POLICE CAPTAIN','POLICE','POLICE_PORTRAIT'),
 'mara':('MARA','DOCKMASTER','MARA_PORTRAIT'), 'otto':('OTTO','DOCKMASTER','OTTO_PORTRAIT'),
 'june':('JUNE','DOCKMASTER','JUNE_PORTRAIT'), 'rico':('RICO','DOCKMASTER','RICO_PORTRAIT'), 'nell':('NELL','DOCKMASTER','NELL_PORTRAIT')}
TOKENS={'captain','location','delivered','tow_count'}
FIELDS={'id','event','enabled','locations','speaker','title','body','detail','choices','once','cooldown_seconds','expires_seconds'}
def fail(message): raise ValueError(message)
def text(value,label,maximum,empty=True):
 if not isinstance(value,str) or len(value)>maximum or (not empty and not value.strip()) or any(ord(c)<32 for c in value):fail(label+': invalid text or length')
 if set(re.findall(r'\{([^{}]+)\}',value))-TOKENS or value.count('{')!=len(re.findall(r'\{[^{}]+\}',value)) or value.count('}')!=value.count('{'):fail(label+': unknown or malformed template token')
def validate(data):
 if not isinstance(data,dict) or set(data)!={'version','entries'} or type(data['version']) is not int or data['version']!=1 or not isinstance(data['entries'],list) or len(data['entries'])>128:fail('Expected version 1 and at most 128 entries')
 ids={}; overrides=set()
 for e in data['entries']:
  if not isinstance(e,dict) or set(e)!=FIELDS:fail('Each entry must have exactly the documented fields')
  ident=e['id']
  if not isinstance(ident,str) or not re.fullmatch(r'[a-z][a-z0-9_.-]{0,63}',ident) or ident in ids:fail('Invalid or duplicate message ID')
  ids[ident]=e
  if e['event'] not in EVENTS or e['speaker'] not in SPEAKERS:fail(ident+': unknown event/speaker')
  mode=EVENTS[e['event']]['mode']
  if type(e['enabled']) is not bool or type(e['once']) is not bool:fail(ident+': enabled/once must be booleans')
  loc=e['locations']
  if not isinstance(loc,list) or not loc or len(set(loc))!=len(loc) or any(x not in EVENTS[e['event']]['locations'] for x in loc):fail(ident+': invalid locations for this event')
  for field,limit,empty in [('title',70,False),('body',140,True),('detail',140,True)]:text(e[field],ident+'.'+field,limit,empty)
  for field,lo,hi in [('cooldown_seconds',0,3600),('expires_seconds',5,120)]:
   if type(e[field]) is not int or not lo<=e[field]<=hi:fail(ident+': invalid '+field)
  if mode!='copy' and e['detail']:fail(ident+': second line is reserved for arrival welcomes; put the message in body')
  choices=e['choices'];required=0 if mode=='copy' else (1 if (e['event'].startswith('islands.') or e['event'] in ('montrose.wake_patrol','montrose.loose_boats','montrose.fireworks')) else 3) if mode=='override' else None
  if not isinstance(choices,list) or (len(choices)!=required if required is not None else not 1<=len(choices)<=4):fail(ident+': wrong number of replies')
  if mode=='copy' and e['speaker']!='host' or mode=='override' and e['speaker']!=('nell' if e['event'].startswith('islands.') else 'gavin' if e['event'] in ('montrose.wake_patrol','montrose.loose_boats','montrose.fireworks') else 'instructor'):fail(ident+': this built-in hook keeps its mission speaker')
  for c in choices:
   if not isinstance(c,dict) or set(c)!={'text','next'}:fail(ident+': invalid choice')
   text(c['text'],ident+'.reply',100,False)
   if not isinstance(c['next'],str):fail(ident+': next must be a message ID or empty')
   if mode=='override' and c['next']:fail(ident+': mission-owned choices cannot branch to authored messages')
  if e['enabled'] and mode in ('copy','override'):
   for location in loc:
    key=(e['event'],location)
    if key in overrides:fail('More than one enabled override for '+str(key))
    overrides.add(key)
 for ident,e in ids.items():
  for c in e['choices']:
   if not c['next']:continue
   target=ids.get(c['next'])
   if target is None or target['event']!='':fail(ident+': follow-up must reference a follow-up entry')
   if not set(e['locations'])<=set(target['locations']):fail(ident+': follow-up does not cover all source locations')
   if e['enabled'] and not target['enabled']:fail(ident+': enabled message links to a disabled follow-up')
 visiting=set();depths={}
 def visit(ident):
  if ident in visiting:fail('Dialogue branch cycle at '+ident)
  if ident in depths:return depths[ident]
  visiting.add(ident);depth=1
  for c in ids[ident]['choices']:
   if c['next']:depth=max(depth,1+visit(c['next']))
  visiting.remove(ident)
  if depth>16:fail('Dialogue chains are limited to 16 messages')
  depths[ident]=depth;return depth
 for ident in ids:visit(ident)
 for event,meta in EVENTS.items():
  if meta['mode']=='event':
   for location in LOCATIONS:
    if sum(e['enabled'] and e['event']==event and location in e['locations'] for e in ids.values())>8:fail('At most eight enabled messages may match one event/location')
 return data

def generate(data):
 validate(data)
 q=lambda s:json.dumps(s,ensure_ascii=True)
 rows=['package com.bargeboss.game;','','/** Generated by tools/dialogue_catalog.py. Edit assets/dialogue/dialogue.json instead. */','final class DialogueScript {','    static final DialogueBook.Entry[] ENTRIES={']
 for e in data['entries']:
  arr=lambda values:'new String[]{'+','.join(q(x) for x in values)+'}'
  args=[q(e['id']),q(e['event']),str(e['enabled']).lower(),arr(e['locations']),q(e['speaker']),q(e['title']),q(e['body']),q(e['detail']),arr(c['text'] for c in e['choices']),arr(c['next'] for c in e['choices']),str(e['once']).lower(),str(e['cooldown_seconds']*60),str(e['expires_seconds']*60)]
  rows.append('        new DialogueBook.Entry('+','.join(args)+'),')
 rows+=['    };','    static final DialogueBook.Speaker[] SPEAKERS={']
 for key,(label,kind,atlas) in SPEAKERS.items():
  if atlas:rows.append('        new DialogueBook.Speaker('+q(key)+','+q(label)+',RadioAudio.'+kind+',SpriteAtlas.'+atlas+'),')
 rows+=['    };','    private DialogueScript(){}','}']
 return '\n'.join(rows)+'\n'
def main():
 ap=argparse.ArgumentParser();ap.add_argument('--check',action='store_true');args=ap.parse_args()
 data=json.loads(SOURCE.read_text());java=generate(data)
 if args.check:
  if not GENERATED.exists() or GENERATED.read_text()!=java:fail('Dialogue Java is stale; run python tools/dialogue_catalog.py')
  print('Dialogue source, event schema, branches and shared Java export verified')
 else:GENERATED.write_text(java)
if __name__=='__main__':main()
