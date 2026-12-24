from pathlib import Path as P
import subprocess as sp,json,sys,os,shutil
if len(sys.argv)!=2: raise SystemExit("python build.py <path to Minecraft version directory>")
root=P(sys.argv[1]).resolve()
os.chdir(P(__file__).resolve().parent)
lib=root.parents[1]/'libraries'
cp=list((lib/'net/neoforged/neoforge/21.1.265').glob('*.jar'))
for entry in json.loads((root/(root.name+'.json')).read_text(encoding='utf-8-sig'))['libraries']:
 a=entry['name'].split(':')
 d=lib/a[0].replace('.','/')/a[1]/a[2]
 cp.extend(d.glob('*.jar'))
for pat in ['sophisticatedcore*','sophisticatedstorage-*','sophisticatedbackpacks*','appliedenergistics2-*','guideme-*']:
 cp.extend((root/'mods').glob(pat+'.jar'))
cp.extend((lib/'net/minecraft/client/1.21.1-20240808.144430').glob('*-srg.jar'))
cp=list(dict.fromkeys(str(p.resolve()).replace(chr(92),'/') for p in cp))
P('classpath.txt').write_text('-classpath "'+os.pathsep.join(cp)+'"',encoding='utf8')

from tempfile import TemporaryDirectory
with TemporaryDirectory(dir='.') as tmp:
 sp.run(['javac','-proc:none','-encoding','UTF-8','--release','21','@classpath.txt','-d',tmp,*map(str,P('code').rglob('*.java'))],check=True)
 sp.run(['jar','cf','VesperCells-2.0.0.jar','-C',tmp,'.','-C','resources','.'],check=True)
