import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;

public class TaskManagerTest {
    private static final LocalDate DAY = LocalDate.of(2027, 1, 10);

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void testSchedule() {
        var manager = new StudentTaskManagementSystem.TaskManager();
        check(manager.peekNext() == null && manager.undo() == null, "Empty manager");
        manager.addTask("Lab", "Networks", DAY, 1);
        manager.addTask("Quiz", "Math", DAY.plusDays(1), 3);
        manager.addTask("Report", "Networks", DAY, 3);
        manager.addTask("Lab notes", "Physics", DAY, 3);
        var ids = manager.allPending().stream().map(t -> t.getId()).toList();
        check(ids.equals(List.of(3, 4, 1, 2)), "Deadline, priority and ID order");
        check(manager.pendingCount() == 4 && manager.peekNext().getId() == 3, "Listing preserves heap");
        check(manager.search("nEtWoRk").size() == 2, "Subject search");
        check(manager.search("LAB").get(0).getId() == 4, "Sorted title search");

        check(manager.updateTask(2, DAY.minusDays(1), 1), "Update");
        check(manager.peekNext().getId() == 2, "Update changes order");
        check(manager.completeTask(2) && manager.completeTask(3), "Complete two tasks");
        check(manager.getCompleted().get(0).getId() == 2, "Completion order");
        check(manager.deleteTask(4), "Delete");
        check(!manager.deleteTask(4) && !manager.completeTask(99)
                && !manager.updateTask(99, DAY, 3), "Reject missing IDs");
        manager.undo();
        check(manager.peekNext().getId() == 4, "Undo delete after invalid operations");
        manager.undo();
        manager.undo();
        check(manager.getCompleted().isEmpty() && manager.peekNext().getId() == 2, "Undo completions");
        manager.undo();
        var restored = manager.search("Quiz").get(0);
        check(restored.getPriority() == 3 && restored.getDeadline().equals(DAY.plusDays(1)), "Undo update");
        check(manager.peekNext().getId() == 3, "Restored order");
        manager.undo();
        check(manager.pendingCount() == 3 && manager.search("notes").isEmpty(), "Undo add");
    }

    private static void testHeapGrowth() {
        var manager = new StudentTaskManagementSystem.TaskManager();
        for (int id = 1; id <= 100; id++) {
            manager.addTask("Task " + id, "DS", DAY.minusDays(id), 2);
        }
        for (int id = 2; id <= 100; id += 2) {
            check(manager.deleteTask(id), "Remove by ID after heap swaps");
        }
        var expected = IntStream.range(0, 50).map(i -> 99 - 2 * i).boxed().toList();
        check(manager.allPending().stream().map(t -> t.getId()).toList().equals(expected),
                "Order after resizing and deleting even IDs");
    }

    public static void main(String[] args) {
        testSchedule();
        testHeapGrowth();
        System.out.println("All task manager tests passed.");
    }
}
