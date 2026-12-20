import zipfile, sys, pathlib, re
p=pathlib.Path('build/group-lab-unsigned.apk')
if not p.exists():sys.exit('FAIL: no candidate module')
with zipfile.ZipFile(p) as z:
 assert z.testzip() is None
 assert len(z.namelist())==len(set(z.namelist()))
 assert set(z.namelist())=={'AndroidManifest.xml','classes.dex','META-INF/xposed/java_init.list','META-INF/xposed/module.prop','META-INF/xposed/scope.list','resources.arsc'}
 assert z.read('META-INF/xposed/scope.list')==b'system\n'
 assert z.read('META-INF/xposed/java_init.list')==b'cc.evan.hclab.Entry\n'
 assert set(z.read('META-INF/xposed/module.prop').splitlines())=={b'minApiVersion=102',b'targetApiVersion=102',b'staticScope=true',b'autoHotReload=false'}
 dex=z.read('classes.dex')
 for k in ['Lcc/evan/hclab/Entry;','assignDisplayGroupLocked','hypercar-media-card','hypercar-map-amap','hypercar-d1','mLogicalDisplays','mDisplayGroupName','onSystemServerStarting']:assert k.encode() in dex,k
 for k in ['hypercar-map-baidu','MapperFixture','LabTest','InputManager','PowerManager','wakeUp','injectInputEvent','Keyguard','Runtime;','java/io/','java/net/','setDisplayPower','requestDisplayPower','com.tencent','com.google.android.youtube']:assert k.encode() not in dex,k
print('PASS: unsigned beta; static system scope; no global policies or input/power APIs in dex')