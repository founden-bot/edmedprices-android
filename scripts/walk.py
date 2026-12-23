"""Walks through the installed app on an emulator the way a person does, checks what each screen says, and keeps pictures of them."""
import re, subprocess, sys, time, xml.etree.ElementTree as ET

OUT = sys.argv[1]
APP = "com.edmedprices.app"


def adb(*args, binary=False):
    out = subprocess.run(["adb", *args], capture_output=True, timeout=60).stdout
    return out if binary else out.decode(errors="replace")


def nodes():
    for _ in range(5):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        try:
            root = ET.fromstring(adb("exec-out", "cat", "/sdcard/ui.xml"))
        except ET.ParseError:
            time.sleep(1)
            continue
        found = []
        for n in root.iter("node"):
            box = [int(v) for v in re.findall(r"-?\d+", n.get("bounds", ""))]
            for words in {n.get("text"), n.get("content-desc")} - {"", None}:
                found.append((words, box))
        return found
    sys.exit("the screen could not be read")


def find(words, seconds=15, last=False):
    until = time.time() + seconds
    while True:
        seen = nodes()
        hits = [b for w, b in seen if (words.search(w) if isinstance(words, re.Pattern) else w == words) and b[3] > b[1]]
        if hits:
            return hits[-1 if last else 0]
        if time.time() > until:
            shot("missing")
            sys.exit(f"not on the screen: {words}\n" + "\n".join(w for w, _ in seen))
        time.sleep(0.7)


def tap(words, **how):
    box = find(words, **how)
    adb("shell", "input", "tap", str((box[0] + box[2]) // 2), str((box[1] + box[3]) // 2))
    time.sleep(1.2)
    print("tapped", words if isinstance(words, str) else words.pattern)


def shot(name):
    time.sleep(1)
    open(f"{OUT}/{name}.png", "wb").write(adb("exec-out", "screencap", "-p", binary=True))
    print("picture", name)


def scroll():
    w, h = map(int, re.findall(r"(\d+)x(\d+)", adb("shell", "wm", "size"))[-1])
    adb("shell", "input", "swipe", str(w // 2), str(int(h * 0.72)), str(w // 2), str(int(h * 0.3)), "500")
    time.sleep(1.2)


def scroll_to(words):
    for _ in range(8):
        if any(w == words for w, _ in nodes()):
            return
        scroll()
    find(words, 1)


def back():
    adb("shell", "input", "keyevent", "BACK")
    time.sleep(1.2)


def start(first="ED med prices"):
    adb("shell", "am", "start", "-W", "-n", f"{APP}/.MainActivity")
    find(first, 40)


demo = ["shell", "am", "broadcast", "-a", "com.android.systemui.demo", "-e", "command"]
adb("shell", "settings", "put", "global", "sysui_demo_allowed", "1")
adb(*demo, "enter")
adb(*demo, "clock", "-e", "hhmm", "0941")
adb(*demo, "battery", "-e", "level", "100", "-e", "plugged", "false")
adb(*demo, "network", "-e", "wifi", "show", "-e", "level", "4")
adb(*demo, "notifications", "-e", "visible", "false")

adb("logcat", "-c")
start()
sellers = find(re.compile(r"^\d+ sellers$"))
shot("compare")
tap("Lowest price")
find("Prescription included")
shot("lowest")
tap("Recommended")
tap("Tadalafil")
find(re.compile("^The medicine in Cialis"))
shot("tadalafil")
tap(re.compile(r"^(From|About|\$).*a dose$"))
find("See this price")
shot("offer")
tap("Save")
find("Saved")
scroll()
scroll_to("What it adds up to")
shot("offer-more")
back()
tap("Sildenafil")
tap(re.compile(r"^(From|About|\$).*a dose$"))
tap("Save")
adb("logcat", "-c")
tap("See this price")
time.sleep(3)
opened = re.findall(r"START u0 .*?dat=(\S+)", adb("logcat", "-d", "ActivityTaskManager:I", "*:S"))
print("opened", opened)
assert any("edmedprices.com" in o for o in opened), "the price opened nothing"
adb("shell", "am", "force-stop", "com.android.chrome")
# The app comes back where the reader left it.
start("See this price")
back()
tap("Filter")
tap("Your state")
tap("Arizona")
tap("I need one")
find("Arizona")
shot("filter")
tap("Done")
find("Arizona, prescription included")
shot("filtered")
tap("Clear")
tap("Cost")
tap("One dose more")
find("9 doses a month")
tap("One dose fewer")
shot("cost")
tap("Saved", last=True)
find("Add a refill reminder")
tap("Add a refill reminder")
shot("refill")
tap("Save", last=True)
tap(re.compile("^Allow$"))
find(re.compile("^Refill due"))
shot("saved")
jobs = adb("shell", "dumpsys", "jobscheduler", APP)
assert "SystemJobService" in jobs, "no reminder was scheduled"
tap("About")
find("Before you order")
shot("about")
scroll_to("Who we are")
scroll_to("Privacy policy")
shot("about-end")

adb("shell", "cmd", "uimode", "night", "yes")
time.sleep(2)
tap("Compare")
shot("dark-compare")
tap(re.compile(r"^(From|About|\$).*a dose$"))
shot("dark-offer")
adb("shell", "cmd", "uimode", "night", "no")
back()

for name, size, density in (("tablet7", "1200x1920", "320"), ("tablet10", "1600x2560", "320")):
    adb("shell", "wm", "size", size)
    adb("shell", "wm", "density", density)
    time.sleep(3)
    adb("shell", "am", "force-stop", APP)
    start()
    tap("Compare")
    shot(name + "-compare")
    tap("Cost")
    shot(name + "-cost")
adb("shell", "wm", "size", "reset")
adb("shell", "wm", "density", "reset")

crashes = [l for l in adb("logcat", "-d", "-b", "crash").splitlines() if APP in l]
assert not crashes, "\n".join(crashes[:20])
print("walked every screen")
