import json
import Inventory
import Quest

try:
    with open("config.json", "r") as f:
        files = json.load(f)
except FileNotFoundError:
    files = {'inventory_file': 'inventory.json', 'quests_file': 'quests.json'}

class QuestLogManager:
    def __init__(self):
        self.inventory = Inventory.Inventory(files['inventory_file'])
        self.quests = []

        try:
            with open(files['quests_file'], "r") as f:
                quests = json.load(f)
                for q in quests:
                    self.quests.append(Quest.Quest(q["name"], q["items"]))
        except FileNotFoundError:
            print(f"Notice: '{files['quests_file']}' not found. Starting with empty quest log.")

    def questList(self):
        if not self.quests:
            print("No quests available.")
            return
        for i, q in enumerate(self.quests):
            print(f"{i+1}. {q.getName()}")
    
    def questView(self, questname):
        q = self.getQuestByName(questname)
        if q:
            print(f"Quest: {q.getName()}")
            print(f"Requeried items:")
            for key, value in q.getItems().items():
                print(f"-{key}: {value}")
            return q
        else:
            print(f"Error: Quest '{questname}' not found.")
    
    def getQuestByName(self, questname):
        for q in self.quests:
            if q.getName().lower() == questname.lower():
                return q
        return None
            
    def questGap(self, questname):
        quest = self.getQuestByName(questname)
        if not quest:
            print(f"Error: Quest '{questname}' not found.")
            return False

        completable = True
        inventoryItems = self.inventory.getItems()
        
        print(f"Missing items for '{quest.getName()}'")
        for key, required_amount in quest.getItems().items():  
            owned_amount = inventoryItems.get(key, 0)
            if required_amount > owned_amount:
                completable = False
                print(f"-{key}: {required_amount - owned_amount}")
           
        return completable

    def questComplete(self, questName):
        quest = self.getQuestByName(questName)
        if not quest:
            print(f"Error: Quest '{questName}' not found.")
            return

        if self.questGap(questName):
            inventoryItems = self.inventory.getItems()
            
            for key, required_amount in quest.getItems().items():
                inventoryItems[key] -= required_amount

            with open(files['inventory_file'], "w") as f:
                 json.dump(self.inventory.getItems(), f, indent=2)
            
            print(f"\nSuccess! You have completed the quest: {questName}")
        else:
            print("\nCannot complete quest. You do not have the required items.")
    
    def questPlan(self):
        inventoryItems = self.inventory.getItems()
        print("Completable Quests:")
        
        for q in self.quests:
            completable = True
            for key, required_amount in q.getItems().items():  
                owned_amount = inventoryItems.get(key, 0)
                if required_amount > owned_amount:
                    completable = False
                    break
            
            if completable:
                print(f"-{q.getName()}")
                