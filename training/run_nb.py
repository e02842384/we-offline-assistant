import json, os
ns = {}
cells = [c["source"] for c in json.load(open("training/train_we.ipynb", encoding="utf-8"))["cells"] if c["cell_type"] == "code"]
for i, src in enumerate(cells):
    exec(src, ns)
    if i == 0 and os.environ.get("SMOKE"):   # CPU smoke test: tiny subset, only checks that every step runs
        for e in ns["D"]["entries"]:
            e["questions"] = e["questions"][:4]
        ns["D"]["out_of_scope"] = ns["D"]["out_of_scope"][:24]
