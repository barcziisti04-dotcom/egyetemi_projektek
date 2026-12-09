import json

try:
    with open("config.json", "r") as f:
        files = json.load(f)
except FileNotFoundError:
    files = {'inventory_file': 'inventory.json', 'report_file': 'report.txt'}

class Inventory:
    def __init__(self, filepath):
        self.filepath = filepath
        try:
            with open(filepath, 'r') as f:
                self._items = json.load(f)
        except FileNotFoundError:
            self._items = {}
            print(f"Notice: '{filepath}' not found. Creating a new empty inventory.")

    def addItem(self, key, n):
        if key in self._items:
            self._items[key] += n
        else:
            self._items[key] = n

        with open(self.filepath, "w") as f:
             json.dump(self._items, f, indent=2)

    def getItems(self):
        return self._items
    
    def useItem(self, key, n):
        if key in self._items:
            if self._items[key] - n >= 0:
                self._items[key] -= n
            else:
                return f"Cannot use {n} {key}, only {self._items[key]} available."
        else:
            return f"Cannot use {n} {key}, item not found in inventory."

        with open(self.filepath, "w") as f:
             json.dump(self._items, f, indent=2)

        return "SUCCESS"
    
    def inventoryProcess(self, filename):
        try:
            with open(filename, "r") as f:
                with open(files['report_file'], "a") as report:
                    for line in f:
                        line = line.strip()
                        if not line: continue
                        
                        data = line.split(" ")
                        if len(data) < 3:
                            report.write(f"ERROR: Malformed line: {line}\n")
                            continue
                            
                        command, item = data[0], data[1]
                        
                        try:
                            amount = int(data[2])
                        except ValueError:
                            report.write(f"ERROR: Invalid amount in line: {line}\n")
                            continue

                        if command == "ADD":
                            self.addItem(item, amount)
                            report.write(f"SUCCESS: {line}\n")
                        elif command == "USE":
                            msg = self.useItem(item, amount)
                            if msg == "SUCCESS":
                                report.write(f"SUCCESS: {line}\n")
                            else:
                                report.write(f"ERROR: {msg}\n")
                        else:
                            report.write(f"ERROR: Unknown command: {command}\n")

        except FileNotFoundError:
            print(f"Error: The file '{filename}' was not found.")