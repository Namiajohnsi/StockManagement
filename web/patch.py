import os

path = r"c:\Users\namia\OneDrive\Desktop\OOSE1\OOSE impl\OOSE impl\web\cdashboard.html"
with open(path, "r", encoding="utf-8") as f:
    content = f.read()

patch1_search = """let cart=[];
let total=0;
let userAuth = null;

document.addEventListener"""

patch1_replace = """let cart=[];
let total=0;
let userAuth = null;
let lastProductsJSON = null;

document.addEventListener"""

patch2_search = """    if(userAuth) {
        loadProducts();
    }"""

patch2_replace = """    if(userAuth) {
        loadProducts();
        // Poll for real-time updates every 3 seconds
        setInterval(loadProducts, 3000);
    }"""

patch3_search = """        const res = await apiCall('/products');
        if (res && res.ok) {
            const productList = document.getElementById('productList');"""

patch3_replace = """        const res = await apiCall('/products');
        if (res && res.ok) {
            const newJSON = JSON.stringify(res.data);
            if (newJSON === lastProductsJSON) return; // Skip DOM update if no changes
            lastProductsJSON = newJSON;

            const productList = document.getElementById('productList');"""

print("Before replace:")
print("p1:", patch1_search in content)
print("p2:", patch2_search in content)
print("p3:", patch3_search in content)

content = content.replace(patch1_search, patch1_replace)
content = content.replace(patch2_search, patch2_replace)
content = content.replace(patch3_search, patch3_replace)

tmp_path = path + ".tmp"
try:
    with open(tmp_path, "w", encoding="utf-8", newline='\n') as f:
        f.write(content)
    os.replace(tmp_path, path)
    print("Success")
except Exception as e:
    print("Error:", e)
