import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from riftart import city
for k in sys.argv[1:] or city.ALL: city.ALL[k]()
