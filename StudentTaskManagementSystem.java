import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

// Student task manager for the Data Structures course.
public class StudentTaskManagementSystem {

    static class Task implements Comparable<Task> {
        private final int id;
        private String title;
        private String subject;
        private LocalDate deadline;
        private int priority; // 1 = Low, 2 = Medium, 3 = High

        Task(int id, String title, String subject, LocalDate deadline, int priority) {
            this.id = id;
            this.title = title;
            this.subject = subject;
            this.deadline = deadline;
            this.priority = priority;
        }

        Task(Task other) {
            this(other.id, other.title, other.subject, other.deadline, other.priority);
        }

        int getId()            { return id; }
        String getTitle()      { return title; }
        String getSubject()    { return subject; }
        LocalDate getDeadline(){ return deadline; }
        int getPriority()      { return priority; }

        void setDeadline(LocalDate d) { this.deadline = d; }
        void setPriority(int p)       { this.priority = p; }

        String priorityLabel() {
            switch (priority) {
                case 3:  return "High";
                case 2:  return "Medium";
                default: return "Low";
            }
        }

        String statusLabel() {
            LocalDate today = LocalDate.now();
            if (deadline.isBefore(today)) return "OVERDUE";
            if (deadline.isEqual(today))  return "DUE TODAY";
            return "Pending";
        }

        // Earlier deadlines come first, then higher priority, then older tasks.
        @Override
        public int compareTo(Task o) {
            int c = deadline.compareTo(o.deadline);
            if (c != 0) return c;
            c = Integer.compare(o.priority, priority);
            if (c != 0) return c;
            return Integer.compare(id, o.id);
        }
    }

    static class TaskHeap {
        private Task[] heap = new Task[10];
        private int size = 0;
        // Look up a task's heap index by ID without scanning the array.
        private final HashMap<Integer, Integer> position = new HashMap<>();

        boolean isEmpty() { return size == 0; }
        int size()        { return size; }

        void insert(Task t) {
            if (size == heap.length) heap = Arrays.copyOf(heap, size * 2);
            heap[size] = t;
            position.put(t.getId(), size);
            size++;
            siftUp(size - 1);
        }

        Task peek() { return size == 0 ? null : heap[0]; }

        Task extractMin() {
            if (size == 0) return null;
            Task top = heap[0];
            removeAt(0);
            return top;
        }

        Task get(int id) {
            Integer idx = position.get(id);
            return idx == null ? null : heap[idx];
        }

        Task removeById(int id) {
            Integer idx = position.get(id);
            if (idx == null) return null;
            Task t = heap[idx];
            removeAt(idx);
            return t;
        }

        List<Task> search(String keyword) {
            List<Task> result = new ArrayList<>();
            String k = keyword.toLowerCase();
            for (int i = 0; i < size; i++) {
                if (heap[i].getTitle().toLowerCase().contains(k)
                        || heap[i].getSubject().toLowerCase().contains(k)) {
                    result.add(heap[i]);
                }
            }
            Collections.sort(result);
            return result;
        }

        // Use a copy to keep the pending heap intact while listing tasks.
        List<Task> sortedList() {
            TaskHeap copy = new TaskHeap();
            for (int i = 0; i < size; i++) copy.insert(heap[i]);
            List<Task> out = new ArrayList<>();
            while (!copy.isEmpty()) out.add(copy.extractMin());
            return out;
        }

        private void removeAt(int i) {
            Task removed = heap[i];
            int last = size - 1;
            swap(i, last);
            heap[last] = null;
            position.remove(removed.getId());
            size--;
            // The task moved from the end may need to move up or down.
            if (i < size) {
                siftDown(i);
                siftUp(i);
            }
        }

        private void siftUp(int i) {
            while (i > 0) {
                int parent = (i - 1) / 2;
                if (heap[i].compareTo(heap[parent]) < 0) {
                    swap(i, parent);
                    i = parent;
                } else break;
            }
        }

        private void siftDown(int i) {
            while (true) {
                int left = 2 * i + 1, right = 2 * i + 2, smallest = i;
                if (left < size && heap[left].compareTo(heap[smallest]) < 0)   smallest = left;
                if (right < size && heap[right].compareTo(heap[smallest]) < 0) smallest = right;
                if (smallest == i) break;
                swap(i, smallest);
                i = smallest;
            }
        }

        private void swap(int a, int b) {
            Task tmp = heap[a];
            heap[a] = heap[b];
            heap[b] = tmp;
            // Keep the ID lookup in sync when tasks move.
            if (heap[a] != null) position.put(heap[a].getId(), a);
            if (heap[b] != null) position.put(heap[b].getId(), b);
        }
    }

    enum ActionType { ADD, DELETE, COMPLETE, UPDATE }

    static class Action {
        final ActionType type;
        final Task task;
        Action(ActionType type, Task task) { this.type = type; this.task = task; }
    }

    static class TaskManager {
        private final TaskHeap pending = new TaskHeap();
        private final LinkedList<Task> completed = new LinkedList<>();
        private final Stack<Action> undoStack = new Stack<>();
        private int nextId = 1;

        Task addTask(String title, String subject, LocalDate deadline, int priority) {
            Task t = new Task(nextId++, title, subject, deadline, priority);
            pending.insert(t);
            undoStack.push(new Action(ActionType.ADD, t));
            return t;
        }

        Task peekNext()               { return pending.peek(); }
        List<Task> allPending()       { return pending.sortedList(); }
        List<Task> search(String k)   { return pending.search(k); }
        List<Task> getCompleted()     { return completed; }
        int pendingCount()            { return pending.size(); }

        boolean completeTask(int id) {
            Task t = pending.removeById(id);
            if (t == null) return false;
            completed.addLast(t);
            undoStack.push(new Action(ActionType.COMPLETE, t));
            return true;
        }

        boolean deleteTask(int id) {
            Task t = pending.removeById(id);
            if (t == null) return false;
            undoStack.push(new Action(ActionType.DELETE, t));
            return true;
        }

        boolean updateTask(int id, LocalDate newDeadline, int newPriority) {
            // Reinserting the task puts it in the right spot after its deadline or priority changes.
            Task t = pending.removeById(id);
            if (t == null) return false;
            // Save a copy before changing the task so undo can restore it.
            undoStack.push(new Action(ActionType.UPDATE, new Task(t)));
            t.setDeadline(newDeadline);
            t.setPriority(newPriority);
            pending.insert(t);
            return true;
        }

        String undo() {
            if (undoStack.isEmpty()) return null;
            Action a = undoStack.pop();
            switch (a.type) {
                case ADD:
                    pending.removeById(a.task.getId());
                    return "Undid ADD of task #" + a.task.getId();
                case DELETE:
                    pending.insert(a.task);
                    return "Restored deleted task #" + a.task.getId();
                case COMPLETE:
                    // Undo works backward, so this is the last task marked complete.
                    completed.removeLast();
                    pending.insert(a.task);
                    return "Moved task #" + a.task.getId() + " back to pending";
                case UPDATE:
                    pending.removeById(a.task.getId());
                    pending.insert(a.task);
                    return "Reverted update of task #" + a.task.getId();
                default:
                    return null;
            }
        }
    }

    private static final Scanner sc = new Scanner(System.in);

    private static String readText(String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = sc.nextLine().trim();
            if (!s.isEmpty()) return s;
            System.out.println("  Input cannot be empty.");
        }
    }

    private static int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            try {
                int v = Integer.parseInt(sc.nextLine().trim());
                if (v >= min && v <= max) return v;
                System.out.println("  Please enter a number between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("  Invalid number, try again.");
            }
        }
    }

    private static LocalDate readDate(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return LocalDate.parse(sc.nextLine().trim());
            } catch (DateTimeParseException e) {
                System.out.println("  Invalid date. Use format yyyy-MM-dd (e.g. 2026-12-25).");
            }
        }
    }

    private static void printTasks(List<Task> list) {
        if (list.isEmpty()) {
            System.out.println("  (no tasks to show)");
            return;
        }
        System.out.printf("%-4s %-28s %-14s %-12s %-9s %s%n",
                "ID", "Title", "Subject", "Deadline", "Priority", "Status");
        System.out.println("-".repeat(80));
        for (Task t : list) {
            System.out.printf("%-4d %-28s %-14s %-12s %-9s %s%n",
                    t.getId(), t.getTitle(), t.getSubject(),
                    t.getDeadline(), t.priorityLabel(), t.statusLabel());
        }
    }

    private static void loadSampleData(TaskManager m) {
        LocalDate today = LocalDate.now();
        m.addTask("Data Structures Assignment", "DS",        today.plusDays(2),  3);
        m.addTask("Database Quiz Prep",         "DBMS",      today.plusDays(5),  2);
        m.addTask("Packet Tracer Lab",          "CN",        today.plusDays(1),  3);
        m.addTask("Read Chapter 4",             "Math",      today.plusDays(10), 1);
        m.addTask("Submit Project Proposal",    "CN",        today.plusDays(2),  2);
        System.out.println("  5 sample tasks loaded.");
    }

    private static void printMenu() {
        System.out.println("\n========== STUDENT TASK MANAGEMENT SYSTEM ==========");
        System.out.println(" 1. Add task");
        System.out.println(" 2. View all pending tasks (most urgent first)");
        System.out.println(" 3. View next urgent task");
        System.out.println(" 4. Mark task as completed");
        System.out.println(" 5. Delete task");
        System.out.println(" 6. Update task deadline / priority");
        System.out.println(" 7. Search tasks (title or subject)");
        System.out.println(" 8. View completed tasks");
        System.out.println(" 9. Undo last action");
        System.out.println("10. Load sample data");
        System.out.println(" 0. Exit");
        System.out.println("====================================================");
    }

    public static void main(String[] args) {
        TaskManager manager = new TaskManager();
        boolean running = true;

        while (running) {
            printMenu();
            int choice = readInt("Choose an option: ", 0, 10);
            System.out.println();

            switch (choice) {
                case 1: {
                    String title = readText("Title   : ");
                    String subject = readText("Subject : ");
                    LocalDate deadline = readDate("Deadline (yyyy-MM-dd): ");
                    int pr = readInt("Priority (1=Low, 2=Medium, 3=High): ", 1, 3);
                    Task t = manager.addTask(title, subject, deadline, pr);
                    System.out.println("  Task added with ID " + t.getId());
                    break;
                }
                case 2:
                    System.out.println("Pending tasks: " + manager.pendingCount());
                    printTasks(manager.allPending());
                    break;
                case 3: {
                    Task next = manager.peekNext();
                    if (next == null) System.out.println("  No pending tasks. Chill!");
                    else {
                        System.out.println("Next urgent task:");
                        printTasks(Collections.singletonList(next));
                    }
                    break;
                }
                case 4: {
                    int id = readInt("Task ID to complete: ", 1, Integer.MAX_VALUE);
                    System.out.println(manager.completeTask(id)
                            ? "  Task marked as completed." : "  No pending task with that ID.");
                    break;
                }
                case 5: {
                    int id = readInt("Task ID to delete: ", 1, Integer.MAX_VALUE);
                    System.out.println(manager.deleteTask(id)
                            ? "  Task deleted." : "  No pending task with that ID.");
                    break;
                }
                case 6: {
                    int id = readInt("Task ID to update: ", 1, Integer.MAX_VALUE);
                    LocalDate d = readDate("New deadline (yyyy-MM-dd): ");
                    int pr = readInt("New priority (1=Low, 2=Medium, 3=High): ", 1, 3);
                    System.out.println(manager.updateTask(id, d, pr)
                            ? "  Task updated." : "  No pending task with that ID.");
                    break;
                }
                case 7: {
                    String key = readText("Keyword: ");
                    printTasks(manager.search(key));
                    break;
                }
                case 8:
                    printTasks(manager.getCompleted());
                    break;
                case 9: {
                    String msg = manager.undo();
                    System.out.println(msg == null ? "  Nothing to undo." : "  " + msg);
                    break;
                }
                case 10:
                    loadSampleData(manager);
                    break;
                case 0:
                    running = false;
                    System.out.println("Goodbye, good luck with your deadlines!");
                    break;
            }
        }
    }
}