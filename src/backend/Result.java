package backend;

// Holds the final result after checking an item
public class Result {
    public String id;
    public String type;
    public String text;
    public String risk;     // "Low", "Medium", "High", or "Not Verified"
    public String category;
    public String details;

    public Result(String id, String type, String text, String risk, String category, String details) {
        this.id = id;
        this.type = type;
        this.text = text;
        this.risk = risk;
        this.category = category;
        this.details = details;
    }
}
