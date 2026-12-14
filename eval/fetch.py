import shutil
from cactus.agent import fetch
fetch.download_platform("android-arm64", "engine", dest="engine/android-arm64")
shutil.copy(fetch.fetch_weights(3, "model"), "app/src/main/assets/needle3.cact")
