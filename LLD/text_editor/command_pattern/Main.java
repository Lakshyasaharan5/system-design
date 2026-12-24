import java.util.Stack;

/*
"", Hello,  World!

"Hello World!"

 hello
 01234 5
  i

Commands:
    insert text
    delete last N chars

Invoker -> text editor

Receivers -> document (insert, delete)

"New t"
undoStack = [delete(3)]
redoStack = []

 */
class Document {
    String content = "";

    public void insert(String text) {
        content += text;
    }

    public String deleteNChars(int n) {
        String deletedText = "";
        if (n >= content.length()) {
            deletedText = new String(content);
            content = "";
            return deletedText;
        }
        deletedText = content.substring(content.length() - n);
        content = content.substring(0, content.length() - n);
        return deletedText;
    }

    public String getContent() {return content;}
}

interface Command {
    void execute();
    void undo();
}

class InsertCommand implements Command {
    Document doc;
    String text;

    public InsertCommand(Document doc, String text) {
        this.doc = doc;
        this.text = text;
    }

    @Override
    public void execute() {
        doc.insert(text);
    }

    @Override
    public void undo() {
        doc.deleteNChars(text.length());
    }
}

class DeleteCommand implements Command {
    Document doc;
    int n;
    String deletedText = "";

    public DeleteCommand(Document doc, int n) {
        this.doc = doc;
        this.n = n;
    }

    @Override
    public void execute() {
        deletedText = doc.deleteNChars(n);
    }

    @Override
    public void undo() {
        doc.insert(deletedText);
    }
}

class TextEditor {
    Stack<Command> undoStack = new Stack<>();
    Stack<Command> redoStack = new Stack<>();

    public void executeCommand(Command command) {
        command.execute();
        undoStack.push(command);
        redoStack.clear();
    }

    public void undoLast() {
        if (undoStack.isEmpty()) {
            System.out.println("Nothing to undo");
            return;
        }
        Command lastCommand = undoStack.pop();
        lastCommand.undo();
        redoStack.push(lastCommand);
    }

    public void redoLast() {
        if (redoStack.isEmpty()) {
            System.out.println("Nothing to redo");
            return;
        }
        Command lastCommand = redoStack.pop();
        lastCommand.execute();
        undoStack.push(lastCommand);
    }

}

public class Main {
    public static void main(String[] args) throws Exception {
        Document document = new Document();
        TextEditor textEditor = new TextEditor();
        System.out.println("Content: " + document.getContent());
        textEditor.executeCommand(new InsertCommand(document, "Hello"));
        System.out.println("Content: " + document.getContent());
        textEditor.executeCommand(new InsertCommand(document, " World!"));
        System.out.println("Content: " + document.getContent());
        textEditor.undoLast();
        System.out.println("Content: " + document.getContent());
        textEditor.redoLast();
        System.out.println("Content: " + document.getContent());
        textEditor.executeCommand(new DeleteCommand(document, 3));
        System.out.println("Content: " + document.getContent());
        textEditor.undoLast();
        System.out.println("Content: " + document.getContent());
    }
}
