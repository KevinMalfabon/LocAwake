import subprocess
import os

adb = os.path.join(os.environ['LOCALAPPDATA'], 'Android', 'Sdk', 'platform-tools', 'adb.exe')
try:
    with open("crash.txt", "w", encoding="utf-8") as f:
        out = subprocess.check_output([adb, 'logcat', '-b', 'crash', '-d', '-t', '500'])
        f.write(out.decode('utf-8', 'ignore'))
except Exception as e:
    with open("crash_err.txt", "w") as f:
        f.write(str(e))
