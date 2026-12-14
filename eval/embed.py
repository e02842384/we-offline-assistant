import cactus
texts = [l[3:].strip() for l in open("app/src/main/assets/kb.txt", encoding="utf-8") if l.startswith("Q: ")]
texts += [l.rstrip("\n").split("\t")[1] for l in open("eval/tests.tsv", encoding="utf-8")]
with cactus.Cactus(tools=[]) as agent, open("vectors.tsv", "w", encoding="utf-8") as out:
    for t in texts:
        out.write(t + "\t" + ",".join("%.6g" % x for x in agent.embed(t)) + "\n")
