from pathlib import Path
import tempfile, json, os, subprocess, shutil
from migrate_links import migrate,offline_uuid
from uuid import uuid4
owner,bot=str(uuid4()),str(offline_uuid("bot-Mine"))
assert migrate({"Alex":["bot-Mine"]},{"Alex":owner},{"bot-Mine":bot})=={owner:["bot-Mine"]}
try: migrate({"Alex":["bot-Mine"]},{"Alex":owner},{"bot-Mine":owner})
except ValueError: pass
else: raise AssertionError
with tempfile.TemporaryDirectory() as tmp:
    d=Path(tmp)
    shutil.copy(Path(__file__).with_name("stats_config.py"),d)
    fake=d/"java"
    fake.write_text('#!/bin/sh\ncp "$4" result.json\n')
    fake.chmod(0o755)
    base={"server":{"sources":[{"path":tmp,"worldName":"world"}]},"players":{"excludeUUIDs":[owner]}}
    (d/"world/players/stats").mkdir(parents=True)
    (d/"config.base.json").write_text(json.dumps(base))
    export=d/"export.json"
    for payload in [json.dumps({"exclude":[bot,bot]})]*2+['{','{"exclude":["invalid"]}']:
        export.write_text(payload)
        run=subprocess.run(["sh",Path(__file__).with_name("update.sh")],env={**os.environ,"PATH":tmp+":"+os.environ["PATH"],"STATS_HOME":tmp,"BOT_EXPORT":str(export)},capture_output=True)
        result=d/"result.json"
        if bot in payload:
            assert run.returncode==0,run.stderr
            data=json.loads(result.read_text())
            assert data["players"]["excludeUUIDs"]==[owner,bot]
            assert data["server"]["sources"][0]["worldName"]=="world/players"
            result.unlink()
        else: assert run.returncode!=0 and not result.exists()
        assert not list(d.glob("config.generated*"))
print("PASS migration, human collision, merge x2, malformed JSON, invalid UUID, temporary cleanup (stub CLI)")
