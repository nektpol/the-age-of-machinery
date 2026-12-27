"""Desktop editor for TAM's native quest JSON; the authoring backend owns validation."""
from pathlib import Path
import tkinter as tk
from zipfile import BadZipFile
from jsonschema.exceptions import ValidationError
from tkinter import filedialog, messagebox, simpledialog, ttk

from campaign_authoring import (CAMPAIGN_ID, MANIFEST, MANIFEST_SCHEMA, empty_pack, export_pack, json_bytes,
                                new_quest, objective_template, progression, quest_path, read_pack,
                                safe_path, save_draft, strict_json, validate_pack)


class CampaignEditor:
    def __init__(self, root, source=None):
        self.root = root
        root.title("The Age of Machinery — Campaign Editor")
        root.geometry("1220x780")
        root.minsize(900, 600)
        self.files = empty_pack()
        self.manifest = strict_json(self.files[MANIFEST])
        self.current = None
        self.dirty = False
        self.source = "New campaign"
        self.status = tk.StringVar()
        root.protocol("WM_DELETE_WINDOW", self.close)

        style = ttk.Style(root)
        style.configure("Title.TLabel", font=("Segoe UI", 13, "bold"))
        style.configure("TButton", padding=(9, 5))
        top = ttk.Frame(root, padding=10)
        top.pack(fill="x")
        ttk.Label(top, text="Campaign editor", style="Title.TLabel").pack(side="left", padx=(0, 20))
        for label, action in [("New", self.new), ("Open folder", self.open_folder), ("Open ZIP", self.open_zip),
                              ("Save draft copy", self.save), ("Validate", self.validate), ("Export ZIP", self.export)]:
            ttk.Button(top, text=label, command=action).pack(side="left", padx=2)
        ttk.Separator(root).pack(fill="x")

        panes = ttk.Panedwindow(root, orient="horizontal")
        panes.pack(fill="both", expand=True, padx=10, pady=10)
        sidebar = ttk.Frame(panes, padding=(0, 0, 10, 0))
        panes.add(sidebar, weight=1)
        ttk.Label(sidebar, text="Quest order", style="Title.TLabel").pack(anchor="w", pady=(0, 6))
        self.quests = tk.Listbox(sidebar, exportselection=False, width=34, font=("Segoe UI", 10), activestyle="none")
        self.quests.pack(fill="both", expand=True)
        self.quests.bind("<<ListboxSelect>>", self.select)
        actions = ttk.Frame(sidebar)
        actions.pack(fill="x", pady=6)
        for label, action in [("+ Quest", self.add_quest), ("Rename ID", self.rename_quest), ("Remove", self.remove_quest)]:
            ttk.Button(actions, text=label, command=action).pack(side="left", padx=2)
        reorder = ttk.Frame(sidebar)
        reorder.pack(fill="x")
        ttk.Button(reorder, text="↑ Earlier", command=lambda: self.move(-1)).pack(side="left", padx=2)
        ttk.Button(reorder, text="↓ Later", command=lambda: self.move(1)).pack(side="left", padx=2)

        tabs = ttk.Notebook(panes)
        panes.add(tabs, weight=4)
        self.tabs = tabs
        editor = ttk.Frame(tabs, padding=8)
        report = ttk.Frame(tabs, padding=8)
        diagnostics = ttk.Frame(tabs, padding=8)
        tabs.add(editor, text="Quest definition")
        tabs.add(report, text="Progression")
        tabs.add(diagnostics, text="Validation")
        self.selected_label = ttk.Label(editor, text="Select a quest", style="Title.TLabel")
        self.selected_label.pack(anchor="w", pady=(0, 8))
        objective_bar = ttk.Frame(editor)
        objective_bar.pack(fill="x", pady=(0, 5))
        self.trigger = tk.StringVar(value="PICKUP_ITEM")
        self.optional = tk.BooleanVar()
        ttk.Combobox(objective_bar, textvariable=self.trigger, values=("PICKUP_ITEM", "CRAFT_ITEM", "KINETIC_ACTIVE", "MACHINE_PROCESS", "MACHINE_TRANSFER", "MACHINE_FLUID_TRANSFER", "MANUAL"),
                     state="readonly", width=19).pack(side="left", padx=2)
        ttk.Checkbutton(objective_bar, text="Optional", variable=self.optional).pack(side="left", padx=2)
        ttk.Button(objective_bar, text="+ Objective", command=self.add_objective).pack(side="left", padx=2)
        ttk.Button(objective_bar, text="+ Hints", command=self.add_hints).pack(side="left", padx=2)
        ttk.Button(objective_bar, text="+ Reward", command=self.add_reward).pack(side="left", padx=2)
        ttk.Button(objective_bar, text="Format JSON", command=self.format_json).pack(side="right", padx=2)
        self.editor = self.text_area(editor, editable=True)
        self.editor.bind("<<Modified>>", self.modified)
        self.editor.configure(state="disabled")

        ttk.Button(report, text="Refresh progression", command=self.show_progression).pack(anchor="w", pady=(0, 8))
        self.report = self.text_area(report)
        ttk.Button(diagnostics, text="Run validation", command=self.validate).pack(anchor="w", pady=(0, 8))
        self.diagnostics = self.text_area(diagnostics)
        ttk.Label(root, textvariable=self.status, padding=(12, 4)).pack(fill="x")
        self.refresh()
        if source is not None:
            self.guard(lambda: self.load(source))

    def text_area(self, parent, editable=False):
        container = ttk.Frame(parent)
        container.pack(fill="both", expand=True)
        text = tk.Text(container, font=("Consolas", 11), wrap="none", undo=editable, padx=10, pady=8,
                       background="#20252c", foreground="#e7edf4", insertbackground="#ffffff", selectbackground="#43678a")
        vertical = ttk.Scrollbar(container, orient="vertical", command=text.yview)
        horizontal = ttk.Scrollbar(container, orient="horizontal", command=text.xview)
        text.configure(yscrollcommand=vertical.set, xscrollcommand=horizontal.set)
        vertical.pack(side="right", fill="y")
        horizontal.pack(side="bottom", fill="x")
        text.pack(fill="both", expand=True)
        if not editable:
            text.configure(state="disabled")
        return text

    def guard(self, action):
        try:
            return action()
        except (OSError, ValueError, RuntimeError, TypeError, KeyError, ValidationError, BadZipFile) as error:
            messagebox.showerror("Campaign editor", str(error), parent=self.root)

    def set_text(self, widget, text, editable=False):
        widget.configure(state="normal")
        widget.delete("1.0", "end")
        widget.insert("1.0", text)
        widget.edit_reset()
        widget.edit_modified(False)
        if not editable:
            widget.configure(state="disabled")

    def mark_dirty(self):
        self.dirty = True
        self.set_status()

    def modified(self, _event):
        if self.editor.edit_modified():
            self.mark_dirty()
            self.editor.edit_modified(False)

    def set_status(self, note=""):
        self.status.set(f"{self.source}  |  {len(self.manifest['quests'])} quests  |  {'Unsaved draft' if self.dirty else 'No unsaved changes'}" + (f"  |  {note}" if note else ""))

    def flush(self):
        if self.current is not None:
            path = quest_path(self.current)
            text = self.editor.get("1.0", "end-1c").encode("utf-8")
            if text != self.files.get(path):
                self.files[path] = text
                self.dirty = True
        self.files[MANIFEST] = json_bytes(self.manifest)

    def refresh(self):
        self.quests.delete(0, "end")
        for index, quest_id in enumerate(self.manifest["quests"]):
            self.quests.insert("end", f"{index + 1:02d}  {quest_id.split(':', 1)[1]}")
        if self.current in self.manifest["quests"]:
            self.quests.selection_set(self.manifest["quests"].index(self.current))
        self.set_status()

    def show(self, quest_id):
        self.current = quest_id
        self.selected_label.config(text=quest_id or "Select a quest")
        if quest_id is None:
            self.set_text(self.editor, "")
        else:
            raw = self.files.get(quest_path(quest_id), b"")
            self.set_text(self.editor, raw.decode("utf-8-sig"), editable=True)
        self.refresh()

    def select(self, _event):
        selected = self.quests.curselection()
        if selected:
            quest_id = self.manifest["quests"][selected[0]]
            if quest_id != self.current:
                self.flush()
                self.guard(lambda: self.show(quest_id))

    def can_discard(self):
        self.flush()
        return not self.dirty or messagebox.askyesno("Unsaved work", "Discard unsaved draft changes?", parent=self.root)

    def new(self):
        if self.can_discard():
            self.files = empty_pack()
            self.manifest = strict_json(self.files[MANIFEST])
            self.dirty = False
            self.source = "New campaign"
            self.show(None)

    def load(self, source):
        files = read_pack(source)
        manifest = strict_json(files[MANIFEST])
        # Empty campaigns are valid editable drafts, but cannot export.
        manifest_for_edit = dict(manifest) if isinstance(manifest, dict) else manifest
        if isinstance(manifest_for_edit, dict) and manifest_for_edit.get("quests") == []:
            manifest_for_edit["quests"] = ["theageofmachinery:placeholder"]
        MANIFEST_SCHEMA.validate(manifest_for_edit)
        if manifest["id"] != CAMPAIGN_ID:
            raise ValueError(f"Expected {CAMPAIGN_ID}.")
        for quest_id in manifest["quests"]:
            path = quest_path(quest_id)
            files.get(path, b"").decode("utf-8-sig")
        self.files, self.manifest = files, manifest
        self.dirty = False
        self.source = str(source)
        self.show(manifest["quests"][0] if manifest["quests"] else None)

    def open(self, source):
        if source and self.can_discard():
            # A malformed manifest must be repaired outside the editor; individual quests can be repaired here.
            try:
                self.load(Path(source))
            except Exception as error:
                messagebox.showerror("Cannot open pack", f"{error}\nRun CLI validation for file/field diagnostics.", parent=self.root)

    def open_folder(self):
        self.open(filedialog.askdirectory(parent=self.root))

    def open_zip(self):
        self.open(filedialog.askopenfilename(parent=self.root, filetypes=[("Datapack ZIP", "*.zip")]))

    def add_quest(self):
        self.flush()
        quest_id = simpledialog.askstring("New quest", "Unique resource ID (namespace:path)", initialvalue="theageofmachinery:new_quest", parent=self.root)
        if not quest_id:
            return

        def add():
            path = quest_path(quest_id)
            if path in self.files or quest_id in self.manifest["quests"]:
                raise ValueError("Quest ID already exists.")
            self.files[path] = json_bytes(new_quest(quest_id))
            self.manifest["quests"].append(quest_id)
            self.mark_dirty()
            self.show(quest_id)
        self.guard(add)

    def rename_quest(self):
        if not self.current:
            return
        self.flush()
        old_id = self.current
        new_id = simpledialog.askstring("Rename quest", "New resource ID. Changing published IDs breaks save identity.",
                                        initialvalue=old_id, parent=self.root)
        if not new_id or new_id == old_id:
            return

        def rename():
            new_path = quest_path(new_id)
            if new_path in self.files or new_id in self.manifest["quests"]:
                raise ValueError("Quest ID already exists.")
            quest = self.selected_document()
            quest["id"] = new_id
            data = json_bytes(quest)
            del self.files[quest_path(old_id)]
            self.files[new_path] = data
            self.manifest["quests"][self.manifest["quests"].index(old_id)] = new_id
            self.mark_dirty()
            self.show(new_id)
        self.guard(rename)

    def remove_quest(self):
        if not self.current:
            return
        if not messagebox.askyesno("Remove quest", f"Remove {self.current} from this draft? The source is not modified.", parent=self.root):
            return
        self.flush()
        order = self.manifest["quests"]
        index = order.index(self.current)
        self.files.pop(quest_path(self.current), None)
        order.pop(index)
        self.mark_dirty()
        self.show(order[min(index, len(order) - 1)] if order else None)

    def move(self, offset):
        if not self.current:
            return
        self.flush()
        order = self.manifest["quests"]
        index = order.index(self.current)
        target = index + offset
        if 0 <= target < len(order):
            order[index], order[target] = order[target], order[index]
            self.mark_dirty()
            self.refresh()

    def selected_document(self):
        if self.current is None:
            raise ValueError("Select or create a quest.")
        obj = strict_json(self.editor.get("1.0", "end-1c"))
        if not isinstance(obj, dict):
            raise ValueError("Quest must be a JSON object.")
        return obj

    def replace_document(self, document):
        self.set_text(self.editor, json_bytes(document).decode("utf-8"), editable=True)
        self.mark_dirty()

    def format_json(self):
        self.guard(lambda: self.replace_document(self.selected_document()))

    def add_objective(self):
        def add():
            quest = self.selected_document()
            objectives = quest["objectives"]
            objective_id = simpledialog.askstring("Add objective", "Unique objective ID", parent=self.root)
            if not objective_id:
                return
            if any(o["id"] == objective_id for o in objectives):
                raise ValueError("Objective ID already exists.")
            objective = objective_template(self.trigger.get(), objective_id)
            objective["optional"] = self.optional.get()
            objectives.append(objective)
            self.replace_document(quest)
        self.guard(add)

    def add_hints(self):
        def add():
            quest = self.selected_document()
            objective_id = simpledialog.askstring("Progressive hints", "Objective ID", parent=self.root)
            if not objective_id:
                return
            selected = next((o for o in quest["objectives"] if o["id"] == objective_id), None)
            if selected is None:
                raise ValueError("Objective not found.")
            existing = selected.get("hints", ["", "", ""])
            if not isinstance(existing, list) or len(existing) != 3:
                existing = ["", "", ""]
            hints = []
            for index, name in enumerate(("General clue", "Specific direction", "Explicit solution")):
                hint = simpledialog.askstring(f"Hint {index + 1}", name, initialvalue=existing[index], parent=self.root)
                if hint is None:
                    return
                hints.append(hint)
            selected["hints"] = hints
            self.replace_document(quest)
        self.guard(add)

    def add_reward(self):
        def add():
            quest = self.selected_document()
            reward_id = simpledialog.askstring("Add reward", "Unique reward ID", parent=self.root)
            if not reward_id:
                return
            target = simpledialog.askstring("Reward group", "Optional objective ID (leave empty for main reward)", parent=self.root)
            if target is None:
                return
            if target and not any(o["id"] == target and o["optional"] for o in quest["objectives"]):
                raise ValueError("Reward group must match an optional objective.")
            item = simpledialog.askstring("Reward type", "Item resource ID (leave empty for experience points)", parent=self.root)
            if item is None:
                return
            amount = simpledialog.askinteger("Reward amount", "Quantity", minvalue=1, maxvalue=2147483647, parent=self.root)
            if amount is None:
                return
            rewards = quest["rewards"]
            all_rewards = rewards["main"] + [r for group in rewards.get("optional", {}).values() for r in group]
            if any(r["id"] == reward_id for r in all_rewards):
                raise ValueError("Reward ID already exists.")
            reward = {"id": reward_id, "type": "ITEM" if item else "EXPERIENCE", "amount": amount}
            if item:
                reward["item"] = item
            group = rewards["main"] if not target else rewards.setdefault("optional", {}).setdefault(target, [])
            group.append(reward)
            self.replace_document(quest)
        self.guard(add)

    def validate(self):
        self.flush()
        result = validate_pack(self.files)
        self.set_text(self.diagnostics, result.format())
        self.tabs.select(2)
        self.set_status("Valid offline" if result.valid else "Fix validation errors")
        return result

    def show_progression(self):
        self.flush()
        result = validate_pack(self.files)
        if not result.valid:
            self.validate()
            return
        self.set_text(self.report, progression(result))
        self.tabs.select(1)

    def save(self):
        self.flush()
        parent = filedialog.askdirectory(title="Choose parent directory for a new draft copy", parent=self.root)
        if not parent:
            return
        name = simpledialog.askstring("Draft directory", "New folder name", initialvalue="campaign-draft", parent=self.root)
        if not name:
            return

        def save():
            if "/" in safe_path(name):
                raise ValueError("Enter a single folder name.")
            destination = Path(parent) / name
            save_draft(self.files, destination)
            self.source = str(destination)
            self.dirty = False
            self.set_status("Draft saved")
        self.guard(save)

    def export(self):
        result = self.validate()
        if not result.valid:
            return
        path = filedialog.asksaveasfilename(parent=self.root, defaultextension=".zip", filetypes=[("Minecraft datapack", "*.zip")],
                                            confirmoverwrite=False)
        if not path:
            return

        def export():
            export_pack(self.files, path)
            messagebox.showinfo("Export complete", f"{path}\nOffline validation passed. Test in a fresh Minecraft world before release.", parent=self.root)
        self.guard(export)

    def close(self):
        if self.can_discard():
            self.root.destroy()


def launch(source=None):
    root = tk.Tk()
    CampaignEditor(root, source)
    root.mainloop()
