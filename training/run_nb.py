import json
ns = {}
for c in json.load(open("training/train_we.ipynb", encoding="utf-8"))["cells"]:
    if c["cell_type"] == "code":
        exec(c["source"], ns)
