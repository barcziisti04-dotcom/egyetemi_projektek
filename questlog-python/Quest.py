class Quest:
    def __init__(self, name, items):
        self._name = name
        self._items = items
        
    def addItem(self, item, amount):
        if item in self._items:
            self._items[item] += amount
        else:
            self._items[item] = amount

    def getName(self):
        return self._name
    
    def getItems(self):
        return self._items
    
    def __str__(self):
        items_str = "\n".join([f"{k}: {v}" for k, v in self._items.items()])
        return f"\n{self._name}\n{items_str}\n"