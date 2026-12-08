"""Builds app/src/main/assets/thoughts.txt: 10 themes x (10 openers x 10 actions x 10 closers) = 10,000 unique thoughts.
Every part is hand-written; the sentences are combinations of them. Re-run after editing: python3 tools/gen_thoughts.py"""
import random, os
T = {
"focus": (
 ["when your mind is scattered","before you open another tab","when the noise gets loud","as the next hour begins","when everything feels urgent","if you only have ten minutes","when distractions come calling","at the start of any task","when you feel pulled in five directions","before you reach for your phone"],
 ["choose one thing","write down the single task that matters","silence one notification","set a timer and begin","clear your desk before you clear your inbox","do the hardest part first","give this moment your full attention","put one thing down","say no to something small","breathe and name your next step"],
 ["and let that be your whole world for now","and notice how much lighter it feels","because depth beats speed","and the rest can wait its turn","and watch the hour become useful","so your effort lands where it counts","and finish before you fidget","and let progress speak for itself","because attention is the quiet kind of power","and the day will begin to bend your way"]),
"courage": (
 ["when your voice shakes","before the big moment arrives","if fear is loud today","when you doubt you are ready","as you stand at the edge of something new","when the easy path calls","if your hands are trembling","when no one is clapping yet","on the day you almost quit","when the first step feels too big"],
 ["take it anyway","speak the first sentence","walk toward the thing that scares you a little","ask the question you have been holding","stand a little straighter","say yes to the invitation","begin before you feel brave","show up even if you are afraid","let your heart lead for a moment","try once more"],
 ["because courage is built by doing","and fear will shrink beside you","and you will meet a stronger version of yourself","because every brave person started shaking","and let the result be a story, not a verdict","so tomorrow's you has something to thank you for","and discover how much you can carry","and let your actions be louder than your doubts","because ready is a feeling, not a requirement","and the path will appear under your feet"]),
"patience": (
 ["when things move slowly","if the answer has not come yet","when growth feels invisible","while you wait for the season to turn","when you want it all today","if progress seems small","when the road is longer than you planned","as the roots grow quietly","when others seem to be ahead","if today asks you to wait"],
 ["trust the pace you are on","keep watering what matters","soften your shoulders","do what you can and let time do the rest","stay with the process","be gentle with your timeline","plant another seed","take the next small turn","rest without quitting","let the day be ordinary"],
 ["because slow is still moving","and good things will arrive on schedule","and you will understand later","because nothing worth keeping is rushed","and your future self will smile","and the quiet work will show itself","so impatience does not steal the joy","and let patience be your strength","because bloom follows root","and keep walking"]),
"kindness": (
 ["when someone is having a hard day","before you reply in anger","when you meet a stranger's eyes","if you have a little to give","when words feel heavy","in a crowded room","when you are tempted to judge","if a friend has gone quiet","at the end of a long day","whenever you can"],
 ["offer a kind word","listen without fixing","hold the door a little longer","send the message you have been postponing","smile first","share what you have","assume the best","say thank you out loud","be softer than you need to be","forgive something small"],
 ["because kindness costs little and lasts long","and watch how it travels","and make the world a little warmer","because you never know what someone is carrying","and let it be your quiet signature","and feel your own heart ease","so someone remembers today fondly","and let goodness be contagious","because gentle people change rooms","and leave things better than you found them"]),
"growth": (
 ["when you feel stuck","after a mistake","if you are learning something new","when comfort starts to feel like a cage","as you look back at who you were","when feedback stings","if you are not where you want to be","on days you feel behind","when the lesson keeps repeating","as you begin again"],
 ["ask what this is teaching you","read one more page","try the thing you are bad at","write down what you learned","stretch a little past easy","thank your younger self","choose curiosity over judgment","practice for five minutes","change one small habit","be a beginner on purpose"],
 ["because growth is rarely loud","and you will outgrow today's doubts","and let each mistake be a teacher","because every expert once started here","and your skills will quietly compound","so you are better by evening than by morning","and keep the part that serves you","and let yourself become","because you are still being written","and give yourself credit for trying"]),
"gratitude": (
 ["when the morning light arrives","before you scroll through what you lack","at the end of today","when life feels ordinary","if you can read this","as you sip something warm","when you remember who helped you","after a quiet meal","when you are tempted to complain","in the middle of a busy week"],
 ["name three things that went well","thank someone who never expected it","notice one small beauty","pause and say what you are grateful for","count your blessings slowly","look around and appreciate one thing","write a note of thanks","smile at what you already have","remember how far you have come","honor the people who shaped you"],
 ["because gratitude turns enough into plenty","and let your heart fill up","and your day will look different","because what we appreciate tends to grow","and carry that warmth forward","and let thankfulness be your habit","so joy has somewhere to land","and realize how rich this moment is","because ordinary days are the real gifts","and let it soften whatever is hard"]),
"discipline": (
 ["when motivation disappears","on the days you do not feel like it","before the excuses begin","when the plan feels boring","if nobody is watching","when the alarm goes off","as habits begin to form","when you want to skip just once","at the start of your routine","if consistency feels hard"],
 ["do it anyway","start with two minutes","keep the promise you made to yourself","follow the plan, not the mood","show up and do your reps","lay out tomorrow's tasks tonight","remove one temptation","finish what you started","make the next right move","put in the work quietly"],
 ["because discipline is self-respect in action","and let habit carry you the rest of the way","and results will arrive as a side effect","because small daily efforts outshine rare bursts","and your future self will salute you","and build the person you want to be","so freedom follows structure","and let consistency speak for you","because champions repeat the boring things","and the streak will become part of who you are"]),
"calm": (
 ["when your thoughts race","if the day has been loud","before you answer that message","when your chest feels tight","as evening settles in","when everything feels like too much","if worry is circling","in the middle of the rush","when your shoulders creep up","after a long breath in"],
 ["breathe out slowly","unclench your jaw","step away from the screen for a minute","feel your feet on the ground","let your eyes rest on something far away","drink some water","slow down your next sentence","put one hand on your chest","listen to the quiet beneath the noise","let the thought pass like a cloud"],
 ["because calm is a skill you can practice","and let the moment be enough","and the storm will settle on its own","because you are safe in this breath","and return to yourself","and you will think more clearly","so peace can catch up with you","and let stillness do its work","because nothing is solved by hurrying","and notice how quickly the weather changes"]),
"creativity": (
 ["when the page is blank","if ideas feel far away","when you fear it will not be good enough","on a plain ordinary afternoon","when inspiration is late","if you are curious about something","as you look at the world sideways","when the old way stops working","before you judge your first draft","when your hands want to make something"],
 ["make something small and imperfect","write the worst version first","borrow a color you do not usually use","take a walk and notice details","combine two ideas that do not belong","sketch it badly and keep going","ask what if","play for ten minutes without a goal","save the strange idea","share a rough draft"],
 ["because creativity loves a beginner","and let curiosity lead the way","and the good ideas will follow the bad ones","because making is the best way to think","and surprise yourself","and the muse will meet you halfway","so your work has a little of you in it","and let the mess become the map","because originality is just honesty","and enjoy the making more than the result"]),
"hope": (
 ["when the night feels long","after a hard season","if nothing seems to be working","when you cannot see the way","as tomorrow waits quietly","when your plans fall apart","on a gray and heavy day","if you feel like giving up","when the news is bad","as the sun comes up again"],
 ["remember that mornings keep arriving","hold on to one good thing","believe in a gentler chapter","keep a small light on","take one hopeful step","tell yourself this will pass","reach out to someone who cares","imagine the version of this that works","let possibility back into the room","be your own sunrise"],
 ["because hard seasons do end","and trust that better days are on their way","and let hope be a quiet decision","because you have survived every hard day so far","and what is broken can still become beautiful","and keep going, gently","so the dark does not get the last word","and you may be closer than you think","because new beginnings hide inside endings","and let tomorrow surprise you"]),
}
out=set()
for a,b,c in T.values():
    assert len(a)==len(b)==len(c)==10
    for x in a:
        for y in b:
            for z in c:
                out.add(x[0].upper()+x[1:]+", "+y+" "+z+".")
lines=sorted(out); random.Random(2026).shuffle(lines)
assert len(lines)==10000, len(lines)
p=os.path.join(os.path.dirname(__file__),"..","app","src","main","assets","thoughts.txt")
open(p,"w",encoding="utf-8").write("\n".join(lines)+"\n"); print(len(lines),"thoughts")
