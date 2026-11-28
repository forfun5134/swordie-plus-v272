# Runs quest, field and portal scripts with no server: the scripts run against a stand-in sm that keeps quest
# state, follows their warps into the next map's script and writes down what each step would send, one line each.
import os
import re

MENU = re.compile(r'#[lL][0-9]+#')
SAY_TYPES = ('say', 'next', 'prev')
BUTTONS = {'next': '01', 'say': '11', 'prev': '10', 'ok': '00'}
WAITS = ('sendDelay', 'zoomCamera', 'zoomCameraBack', 'moveCamera', 'releaseCamera', 'forcedMove', 'sayMonologue',
         'narration', 'playVideoByScript', 'closeStoryUI', 'sendBossGuide')
ANSWERS = ('__', 'has', 'is', 'get', 'can')
REPLIES = ('>pick', '>yes', '>no')
INNER_SPEAKER = 4
STARTED = 1
DONE = 2
TAB = chr(9)
CRLF = chr(13) + chr(10)
LF = chr(10)
SHOWN_LF = chr(92) + 'n'


def shown(text):
    return text.replace(CRLF, LF).replace(LF, SHOWN_LF)


class StopScript(Exception):
    pass


class Field(object):
    def __init__(self, sm):
        self.sm = sm

    def getId(self):
        return self.sm.field


class StandIn(object):
    def __init__(self, out, chr, end_quests, end_mobs, any_value):
        self.out = out
        self.chr = chr
        self.end_quests = end_quests
        self.end_mobs = end_mobs
        self.any_value = any_value
        self.quests = {}
        self.ex = {}
        self.killed = set()
        self.records = set()
        self.answers = []
        self.owned = set()
        self.field = 0
        self.begin()

    def begin(self):
        self.speaker = 0
        self.param = 0
        self.color = 0
        self.inner = 0
        self.last = None
        self.warp_to = None

    def line(self, *parts):
        self.out.add(TAB.join([str(p) for p in parts]))

    def __getattr__(self, name):
        if name.startswith(ANSWERS):
            raise AttributeError('the stand-in has no answer for sm.%s' % name)

        def call(*args):
            if name in WAITS:
                self.last = None
            return 0
        return call

    def getChr(self):
        return self.chr

    def getFieldID(self):
        return self.field

    def dispose(self, *args):
        raise StopScript()

    def isSceneSkipping(self):
        return False

    def canHold(self, *args):
        return True

    def hasQuest(self, quest):
        return self.quests.get(quest) == STARTED

    def hasQuestCompleted(self, quest):
        return self.quests.get(quest) == DONE

    def startQuest(self, quest):
        self.quests[quest] = STARTED
        self.line('quest', quest, 'started')

    def isComplete(self, quest):
        quests = self.end_quests.get(quest) or []
        mobs = self.end_mobs.get(quest) or []
        return all([self.hasQuestCompleted(q) for q in quests]) and all([m in self.killed for m in mobs])

    def completeQuest(self, quest):
        return self.hasQuest(quest) and self.isComplete(quest) and self.completeQuestNoCheck(quest)

    def completeQuestNoCheck(self, quest):
        self.quests[quest] = DONE
        self.line('quest', quest, 'complete')
        return True

    def getQuestEx(self, quest, key):
        return self.ex.get(quest, {}).get(key, '')

    def setQuestEx(self, quest, key, value=None):
        values = {key: value} if value is not None else dict(key)
        record = self.ex.setdefault(quest, {})
        changed = sorted([(str(k), str(v)) for k, v in values.items() if record.get(str(k)) != str(v)])
        for k, v in values.items():
            record[str(k)] = str(v)
        pairs = ['%s=%s' % (k, '*' if quest in self.any_value else v) for k, v in changed]
        if quest in self.records:
            self.line('ex', quest, ';'.join(pairs) or '(same)')

    def setSpeakerType(self, speaker):
        self.speaker = speaker

    def setParam(self, param):
        self.param = param

    def setColor(self, color):
        self.color = color

    def setInnerOverrideSpeakerTemplateID(self, npc):
        self.inner = npc

    def head(self):
        return [self.speaker, self.param, self.color, self.inner if self.param & INNER_SPEAKER else 0]

    def answer(self, kind):
        if not self.answers or self.answers[0][0] != kind:
            self.line('unanswered', kind)
            raise StopScript()
        given = self.answers.pop(0)
        self.line(*given[1])
        return given[2]

    def talk(self, kind, text):
        if MENU.search(text.replace(CRLF, '').replace(LF, '')):
            self.last = 'menu'
            self.line('menu', *(self.head() + [shown(text)]))
            return self.answer('pick')
        if kind == 'yesno':
            self.last = kind
            self.line('yesno', *(self.head() + [shown(text)]))
            return self.answer('yesno')
        if kind == 'say' and self.last not in SAY_TYPES:
            kind = 'next'
        self.last = kind
        self.line('say', *(self.head() + [BUTTONS[kind], shown(text)]))
        return 1

    def sendNext(self, text):
        return self.talk('next', text)

    def sendSay(self, text):
        return self.talk('say', text)

    def sendPrev(self, text):
        return self.talk('prev', text)

    def sendSayOkay(self, text):
        return self.talk('ok', text)

    def sendAskYesNo(self, text):
        return self.talk('yesno', text)

    def askTutorialSkip(self, *args):
        self.last = None
        self.line('storyui')
        return self.answer('yesno')

    def giveItem(self, item, quantity=1):
        self.owned.add(item)
        self.line('item', item, quantity)

    def giveAndEquip(self, item):
        self.owned.add(item)

    def hasItem(self, item, *args):
        return item in self.owned

    def isEquipped(self, item):
        return item in self.owned

    def getNpcObjectIdByTemplateId(self, npc):
        return 0

    def questJobAdvanceUnstarted(self, quest, *args):
        self.completeQuestNoCheck(quest)

    def setMapTaggedObjectSmoothVisible(self, tag, visible, *args):
        self.line('tag', tag, 1 if visible else 0)

    def addPopUpSay(self, npc, duration, text, *args):
        self.line('popup', npc, duration, shown(text))

    def playSound(self, path, *args):
        self.line('sound', path)

    def openUI(self, ui):
        self.line('ui', ui if isinstance(ui, int) else ui.getVal())

    def progressMessageFont(self, *args):
        self.line('notice', shown(args[-1]))

    def playWebVideoAndWait(self, url):
        self.last = None
        self.line('video', url)
        return 1

    def warp(self, field, *args):
        self.warp_to = field

    def warpInstanceIn(self, field, *args):
        self.warp_to = field

    def warpInstanceOut(self, field, *args):
        self.warp_to = field


class Chain(object):
    def __init__(self, sm, start_needs, field_scripts, portal_scripts, npc_scripts):
        self.sm = sm
        self.start_needs = start_needs
        self.field_scripts = field_scripts
        self.portal_scripts = portal_scripts
        self.npc_scripts = npc_scripts

    def run(self, kind, name, parent):
        sm = self.sm
        sm.begin()
        try:
            execfile('scripts/%s/%s.py' % (kind, name), {'sm': sm, 'chr': sm.chr, 'field': Field(sm), 'parentID': parent})
        except StopScript:
            pass
        if sm.warp_to is not None:
            sm.field = sm.warp_to
            sm.line('field', sm.field)
            self.arrive()

    def arrive(self):
        name = self.field_scripts.get(self.sm.field) or 'enter_%d' % self.sm.field
        if os.path.isfile('scripts/field/%s.py' % name):
            self.run('field', name, self.sm.field)

    def startable(self, quest):
        needs = self.start_needs.get(quest) or {}
        return not self.sm.quests.get(quest) and not [q for q in needs if self.sm.quests.get(q) != needs.get(q)]

    def ask(self, request):
        sm = self.sm
        if request[0] == '>enter':
            sm.field = int(request[1])
            self.arrive()
        elif request[0] == '>kill':
            sm.killed.update([m for q in sm.quests if sm.hasQuest(q) for m in (sm.end_mobs.get(q) or [])])
        elif request[0] == '>portal':
            name = self.portal_scripts.get(sm.field)
            if name:
                self.run('portal', name, 0)
            else:
                sm.line('refused', 'portal', sm.field)
        elif request[0] == '>npc':
            npc = int(request[1])
            name = self.npc_scripts.get(npc) or str(npc)
            if os.path.isfile('scripts/npc/%s.py' % name):
                self.run('npc', name, npc)
            else:
                sm.line('refused', 'npc', npc)
        elif request[0] == '>quest':
            quest = int(request[2])
            start = request[1] == 'start'
            if start and not self.startable(quest) or not start and not sm.hasQuest(quest):
                sm.line('refused', request[1], quest)
            else:
                self.run('quest', 'q%d%s' % (quest, 's' if start else 'e'), quest)

    def play(self, path):
        sm = self.sm
        lines = [l.rstrip(CRLF).split(TAB) for l in open(path) if l.strip() and not l.startswith('#')]
        for held in [l for l in lines if l[0] == '=records']:
            sm.records = set([int(r) for r in held[1:]])
        for held in [l for l in lines if l[0] == '=ex']:
            sm.ex[int(held[1])] = dict([pair.split('=', 1) for pair in held[2].split(';')])
        for held in [l for l in lines if l[0] == '=quest']:
            sm.quests[int(held[1])] = STARTED if held[2] == 'started' else DONE
        lines = [l for l in lines if not l[0].startswith('=')]
        requests = [i for i, l in enumerate(lines) if l[0].startswith('>') and l[0] not in REPLIES]
        for n, i in enumerate(requests):
            until = requests[n + 1] if n + 1 < len(requests) else len(lines)
            sm.answers = []
            for l in lines[i + 1:until]:
                if l[0] == '>pick':
                    sm.answers.append(('pick', l, int(l[1])))
                elif l[0] in ('>yes', '>no'):
                    sm.answers.append(('yesno', l, l[0] == '>yes'))
            sm.line(*lines[i])
            self.ask(lines[i])
