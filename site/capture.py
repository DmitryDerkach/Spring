"""2026: records what the "Spring under the hood" page shows, from this commit's code, into site/captures.js.

  python3 site/capture.py      (from the repository root; needs JDK 11+ and Docker; ~1 minute)

It runs ./run.sh (the whole course: CourseRunner, the database reset before the run) and splits the output by step.
Every output line is classified: SQL that Hibernate printed (show_sql + format_sql), log lines (logger : message),
"--- " lines of CourseRunner and everything else the course classes print themselves (BPP proxies, BFPP, listener).
The Java code of a step is read from CourseRunner.java, the course classes it uses - from src/main.
The CI job "pages" runs this script and deploys site/index.html + site/captures.js.
"""
import json
import os
import re
import subprocess
import sys
from datetime import datetime, timezone

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ANSI = re.compile(r"\x1b\[[0-9;]*m")
RULE = "=" * 100
MAIN = "src/main/java/"

# step -> the course files it shows (the order of CourseRunner.STEPS)
FILES = {
    "ioc": ["spring/ioc/Container.java", "spring/ioc/IocExample.java"],
    "context": ["spring/ApplicationRunner.java", "spring/database/pool/ConnectionPool.java"],
    "bfpp": ["spring/bfpp/LogBeanFactoryPostProcessor.java", "spring/bfpp/VerifyPropertyBeanFactoryPostProcessor.java"],
    "config": ["spring/configuration/ApplicationConfiguration.java", "spring/database/repository/UserRepository.java"],
    "profiles": ["spring/configuration/condition/JpaCondition.java", "spring/configuration/JpaConfiguration.java",
                 "web/config/WebConfiguration.java"],
    "properties": ["spring/configuration/DatabaseProperties.java", "../resources/application.yaml"],
    "bpp": ["spring/database/repository/CompanyCrudRepository.java", "spring/bpp/InjectBeanPostProcessor.java",
            "spring/bpp/TransactionBeanPostProcessor.java", "spring/bpp/AuditingBeanPostProcessor.java"],
    "events": ["spring/service/CompanyService.java", "spring/listener/entity/EntityListener.java",
               "spring/listener/entity/EntityEvent.java"],
    "jpa": ["spring/database/repository/CompanyRepository.java", "spring/database/entity/Company.java"],
}
# files that did not exist in 2022 (everything else is the code of 2022 with 2026 comments/fixes)
NEW_2026 = {"spring/ioc/IocExample.java", "spring/database/repository/CompanyCrudRepository.java",
            "spring/database/repository/CrudRepository.java", "spring/CourseRunner.java"}
LOG = re.compile(r"^(INFO|WARN|ERROR|DEBUG) +(\S+) : (.*)$")


def bash():
    for candidate in (r"C:\Program Files\Git\bin\bash.exe", r"C:\Programming\Git\bin\bash.exe"):
        if os.name == "nt" and os.path.exists(candidate):
            return candidate
    return "bash"


def run(args):
    r = subprocess.run(args, cwd=ROOT, capture_output=True, text=True, encoding="utf-8", errors="replace")
    if r.returncode != 0:
        sys.stderr.write(r.stdout + r.stderr)
        raise SystemExit(f"failed: {' '.join(args)} (exit {r.returncode})")
    return ANSI.sub("", r.stdout).replace("\r\n", "\n")


def read(path):
    with open(os.path.join(ROOT, path), encoding="utf-8") as f:
        return f.read().replace("\r\n", "\n").expandtabs(4)


def step_sources():
    """the body of every step method of CourseRunner, without the common indentation"""
    src = read(MAIN + "spring/CourseRunner.java")
    sources = {}
    for m in re.finditer(r"\n    private static void (\w+)\(String\[\] args\) \{\n(.*?)\n    \}\n", src, re.S):
        sources[m.group(1)] = "\n".join(l[8:] if l.startswith("        ") else l.strip() for l in m.group(2).split("\n"))
    return sources


def parse_step(body):
    """a list of items {"kind": sql|log|runner|out, "text": ...}; consecutive lines of one kind are merged"""
    items = []

    def add(kind, text):
        if items and items[-1]["kind"] == kind and kind != "sql":
            items[-1]["text"] += "\n" + text
        else:
            items.append({"kind": kind, "text": text})

    lines = body.split("\n")
    i = 0
    while i < len(lines):
        line = lines[i]
        if line.startswith("Hibernate: "):
            sql = []
            i += 1
            while i < len(lines) and lines[i].startswith("    "):
                sql.append(lines[i][4:])
                i += 1
            items.append({"kind": "sql", "text": "\n".join(sql).rstrip()})
            continue
        if line.strip():
            m = LOG.match(line)
            if m:
                add("log", f"{m.group(2)} : {m.group(3)}")
            elif line.startswith("--- "):
                add("runner", line[4:])
            else:
                add("out", line)
        i += 1
    return items


def main():
    print("./run.sh (the whole course)", flush=True)
    out = run([bash(), "./run.sh"])
    blocks = out.split(RULE + "\n")
    # blocks: [before, title, body, title, body, ...]
    steps = []
    sources = step_sources()
    for i in range(1, len(blocks) - 1, 2):
        m = re.match(r"STEP (\d+)/(\d+): (\w+) - (.*)", blocks[i].strip())
        if not m:
            raise SystemExit(f"unexpected step title: {blocks[i]!r}")
        key = m.group(3)
        files = [{"path": (MAIN + f).replace("java/../", ""), "name": f.rsplit("/", 1)[-1],
                  "new2026": f in NEW_2026, "code": read((MAIN + f).replace("java/../", ""))} for f in FILES[key]]
        steps.append({"n": int(m.group(1)), "key": key, "title": m.group(4), "code": sources.get(key, ""),
                      "files": files, "items": parse_step(blocks[i + 1])})
    if [s["key"] for s in steps] != list(FILES):
        raise SystemExit(f"expected the steps {list(FILES)}, found {[s['key'] for s in steps]}")
    pom = read("pom.xml")
    data = {
        "generated": datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M UTC"),
        "commit": run(["git", "rev-parse", "--short", "HEAD"]).strip(),
        "boot": re.search(r"spring-boot-starter-parent</artifactId>\s*<version>([^<]+)<", pom).group(1),
        "steps": steps,
    }
    target = os.path.join(ROOT, "site", "captures.js")
    with open(target, "w", encoding="utf-8", newline="\n") as f:
        f.write("// generated by site/capture.py - do not edit by hand\n")
        f.write("window.CAPTURES = " + json.dumps(data, ensure_ascii=False, indent=1) + ";\n")
    print(f"wrote {target}: {len(steps)} steps", flush=True)


if __name__ == "__main__":
    main()
