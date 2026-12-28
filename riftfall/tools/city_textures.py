import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from riftart import city, staff
ALL = dict(city.ALL, staff=staff.staff)
for k in sys.argv[1:] or ALL: ALL[k]()
