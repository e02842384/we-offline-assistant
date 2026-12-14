import json
C = []
md = lambda s: C.append(dict(cell_type="markdown", metadata={}, source=s))
code = lambda s: C.append(dict(cell_type="code", metadata={}, execution_count=None, outputs=[], source=s))
md("# تدريب Needle 3 على بيانات WE (غير رسمي)\n\n1. ارفع `we.json` على Google Drive.\n2. من Colab: Runtime ثم Change runtime type ثم GPU.\n3. Runtime ثم Run all، ووافق على ربط Drive.\n\nفي الآخر هينزل `we_model.zip`. **اقرا نتيجة الاختبار قبل ما تعتمد على النموذج.**")
code("""import glob, json, os, subprocess, sys, zipfile
try:
    from google.colab import drive, files
    drive.mount('/content/drive')
    OUT = '/content/drive/MyDrive'
    found = glob.glob(OUT + '/**/we.json', recursive=True)
except ImportError:
    files, OUT = None, '.'
    found = glob.glob('training/we.json') + glob.glob('we.json')
assert found, 'ملف we.json مش موجود على Drive'
D = json.load(open(found[0], encoding='utf-8'))
print(found[0], len(D['entries']), 'موضوع')""")
code("""subprocess.check_call([sys.executable, '-m', 'pip', 'install', '-q', 'cactus-compute[train]==4.3.1'])""")
code("""TOOL = {'name': 'answer_we', 'description': 'Answer a question about WE Telecom Egypt. Call only if one topic matches exactly.',
        'parameters': {'type': 'object', 'properties': {'topic': {'type': 'string', 'enum': [e['id'] for e in D['entries']]}}, 'required': ['topic']}}
rows = [{'query': q, 'tools': [TOOL], 'answers': [{'name': 'answer_we', 'arguments': {'topic': e['id']}}]} for e in D['entries'] for q in e['questions']]
rows += [{'query': q, 'tools': [TOOL], 'answers': []} for q in D['out_of_scope']]
with open('data.jsonl', 'w', encoding='utf-8') as f:
    for r in rows: f.write(json.dumps(r, ensure_ascii=False) + '\\n')
print(len(rows), 'مثال تدريب')""")
code("""def run(*a):
    print('>', *a, flush=True)
    subprocess.check_call(['cactus', *a])
EPOCHS = os.environ.get('EPOCHS', '8')
run('finetune', 'data.jsonl', '--epochs', EPOCHS, '--batch-size', '32')
run('build', 'checkpoints/needle3.safetensors', '--lora', 'checkpoints/needle_lora.safetensors', '--out', 'we.cact')""")
code("""import cactus, re
UNKNOWN = D['unknown']
BY_ID = {e['id']: e for e in D['entries']}
def numbers(s):
    return set(re.findall(r'\\d+', s.translate(str.maketrans('٠١٢٣٤٥٦٧٨٩', '0123456789'))))
agent = cactus.Cactus(weights='we.cact', tools=[TOOL], stateless=True)
def ask(q):
    calls = agent.complete(q).get('function_calls') or []
    if len(calls) != 1: return UNKNOWN
    e = BY_ID.get(calls[0].get('arguments', {}).get('topic'))
    # حماية: لو السؤال فيه رقم مش موجود في الموضوع ده، يبقى مش عارف
    if not e or not numbers(q) <= set().union(*map(numbers, e['questions'])): return UNKNOWN
    return e['answer']
inside = [(q, e['answer']) for e in D['entries'] for q in e['test']]
outside = [(q, UNKNOWN) for q in D['out_of_scope_test']]
report = []
for name, tests in (('من جوه البيانات', inside), ('من بره البيانات', outside)):
    wrong = [(q, ask(q)) for q, a in tests if ask(q) != a]
    report.append(f'{name}: {len(tests) - len(wrong)}/{len(tests)}')
    report += [f'   غلط: {q} => {got}' for q, got in wrong]
report = '\\n'.join(report)
print(report)""")
code("""open('report.txt', 'w', encoding='utf-8').write(report)
path = os.path.join(OUT, 'we_model.zip')
with zipfile.ZipFile(path, 'w') as z:
    z.write('we.cact'); z.write(found[0], 'we.json'); z.write('report.txt')
print('اتحفظ في', path)
if files: files.download(path)""")
json.dump(dict(cells=C, metadata={"accelerator": "GPU", "kernelspec": {"name": "python3", "display_name": "Python 3"}}, nbformat=4, nbformat_minor=5),
          open("training/train_we.ipynb", "w", encoding="utf-8"), ensure_ascii=False, indent=1)
