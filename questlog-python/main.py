import sys
import json
import shlex
import QuestLogManager

try:
    with open("config.json", "r") as f:
        files = json.load(f)
except FileNotFoundError:
    print("ERROR: config.json not found.")
    sys.exit(1)

def main():
    quests = QuestLogManager.QuestLogManager()
    
    arg_command = sys.argv[1] if len(sys.argv) > 1 else None

    # Interactive Mode
    if arg_command == "manage":
        print("Entering interactive mode. Type 'exit' to quit.")
        while True:
            try:
                user_input = input("> ").strip()
            except EOFError:
                break
                
            if not user_input:
                continue
                
            parts = shlex.split(user_input)
            cmd = parts[0].lower()

            if cmd == "exit":
                print("Inventory saved. Goodbye!")
                break
                
            elif cmd == "quest":
                if len(parts) < 2:
                    print("Usage: quest [list|view|gap|complete] ...")
                    continue
                subcmd = parts[1].lower()
                
                if subcmd == "list":
                    quests.questList()
                elif subcmd == "view" and len(parts) >= 3:
                    quests.questView(parts[2])
                elif subcmd == "gap" and len(parts) >= 3:
                    quests.questGap(parts[2])
                elif subcmd == "complete" and len(parts) >= 3:
                    quests.questComplete(parts[2])
                else:
                    print(f"Unknown quest command or missing arguments: {' '.join(parts)}")
                    
            elif cmd == "plan":
                quests.questPlan()
                
            elif cmd == "inventory":
                if len(parts) < 2:
                    print("Usage: inventory [add|use|process] ...")
                    continue
                subcmd = parts[1].lower()
                
                if subcmd == "add" and len(parts) >= 4:
                    item = parts[2]
                    try:
                        amount = int(parts[3])
                        quests.inventory.addItem(item, amount)
                        print(f"Added {amount} {item}(s).")
                    except ValueError:
                        print("Error: Amount must be a valid number.")
                        
                elif subcmd == "use" and len(parts) >= 4:
                    item = parts[2]
                    try:
                        amount = int(parts[3])
                        msg = quests.inventory.useItem(item, amount)
                        if msg == "SUCCESS":
                            print(f"Successfully used {amount} of '{item}'.")
                        else:
                            print(msg)
                    except ValueError:
                        print("Error: Amount must be a valid number.")
                        
                elif subcmd == "process" and len(parts) >= 3:
                    filename = parts[2]
                    quests.inventory.inventoryProcess(filename)
                    print(f"Batch processing complete. See '{files.get('report_file', 'reports/report.txt')}' for details.")
                else:
                    print(f"Unknown inventory command or missing arguments: {' '.join(parts)}")
            else:
                print(f"Unknown command: {cmd}")
                
    # Command Line Mode
    else:
        if arg_command == "questView" and len(sys.argv) > 2:
            quests.questView(sys.argv[2])
            
        elif arg_command == "questComplete" and len(sys.argv) > 2:
            quests.questComplete(sys.argv[2])
            
        elif arg_command == "questGap" and len(sys.argv) > 2:
            quests.questGap(sys.argv[2])
            
        elif arg_command == "questList":
            quests.questList()

        elif arg_command == "plan":
            quests.questPlan()
            
        elif arg_command == "inventoryAdd" and len(sys.argv) > 3:
            try:
                amount = int(sys.argv[3])
                quests.inventory.addItem(sys.argv[2], amount)
                print(f"Added {amount} {sys.argv[2]}(s).")
            except ValueError:
                print("Error: Amount must be a valid number.")

        elif arg_command == "inventoryUse" and len(sys.argv) > 3:
            try:
                amount = int(sys.argv[3])
                msg = quests.inventory.useItem(sys.argv[2], amount)
                print(msg if msg != "SUCCESS" else f"Successfully used {amount} {sys.argv[2]}(s).")
            except ValueError:
                print("Error: Amount must be a valid number.")

        elif arg_command == "inventoryProcess" and len(sys.argv) > 2:
            quests.inventory.inventoryProcess(sys.argv[2])
            
        elif arg_command is not None:
            print(f"Unknown command or missing arguments: {arg_command}")

if __name__ == "__main__":
    main()