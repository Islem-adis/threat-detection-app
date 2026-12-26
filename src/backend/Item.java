package backend;

// Holds one input row (ID, Type, and Content) before checking
public class Item {
    public String id;
    public String type; // "URL" or "MESSAGE"
    public String text;

    public Item(String id, String type, String text) {
        this.id = id;
        this.type = type;
        this.text = text;
    }
}
