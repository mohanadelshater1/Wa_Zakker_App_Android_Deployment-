import re
with open('app/src/main/java/com/example/ui/screens/MainDashboard.kt', 'r') as f:
    content = f.read()

replacement = """
        val fusedLocationClient = remember { 
            LocationServices.getFusedLocationProviderClient(context) 
        }
"""
content = re.sub(r'val fusedLocationClient = remember \{.*?LocationServices.getFusedLocationProviderClient\(attrCtx\)\s*\}', replacement.strip(), content, flags=re.DOTALL)

with open('app/src/main/java/com/example/ui/screens/MainDashboard.kt', 'w') as f:
    f.write(content)
