import java.time.LocalDateTime;
import java.util.*;
import java.lang.*;
/*
Designing Stack Overflow
Requirements:
    Users can post questions, answer questions, and comment on questions and answers.
    Users can vote on questions and answers.
    Questions should have tags associated with them.
    Users can search for questions based on keywords, tags, or user profiles.
    The system should assign reputation score to users based on their activity and the quality of their contributions.
    The system should handle concurrent access and ensure data consistency.

end user flow:
    user post question -> how to enable kafka in springboot [comments, votes] [tags]

    other users answer -> answer 1 [comments, votes]
                          answer 2 [comments, votes]


    User:
        id, name, reputation

    enum VoteType:
        UP, DOWN

    abstract Post:
        id, author, createdAt, content
        Map<user id, vote type> // to avoid duplicate votes
        List<Comment>

        updateReputation(vote type)
            update author reputation

        Question:
            List<String> tags

        Answer:
            Question original question

        Comment:
            same as parent Post

    StackOverflow:
        Map<id, user>
        Map<id, post>

        postQuestion(userId, question)
        postAnswer(userId, question id, answer)
        addComment(userId, post id, comment)
        upVote(userId, post id)
        downVote(userId, post id)

 */
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

class User {
    int id;
    String name;
    int reputation = 0;
    User(int id, String name) { this.id = id; this.name = name; }
    void addReputation(int delta) { this.reputation += delta; }
}

enum VoteType { UP, DOWN }

abstract class Post {
    int id;
    User author;
    String content;
    LocalDateTime createdAt;
    List<Comment> comments = new ArrayList<>();
    Map<Integer, VoteType> userVotes = new HashMap<>();   // userId -> their vote (prevents duplicates)

    Post(int id, User author, String content) {
        this.id = id; this.author = author; this.content = content;
        this.createdAt = LocalDateTime.now();
    }

    // one method handles up and down; reputation follows the vote
    synchronized void vote(int userId, VoteType newVote) {
        VoteType existing = userVotes.get(userId);
        if (existing == newVote) return;                 // already voted this way, no-op

        // reverse the reputation effect of a previous (different) vote, if any
        if (existing == VoteType.UP)   author.addReputation(-10);
        if (existing == VoteType.DOWN) author.addReputation(+2);

        // apply the new vote's reputation effect
        if (newVote == VoteType.UP)   author.addReputation(+10);
        if (newVote == VoteType.DOWN) author.addReputation(-2);

        userVotes.put(userId, newVote);
    }

    synchronized int getVoteCount() {
        int score = 0;
        for (VoteType v : userVotes.values()) score += (v == VoteType.UP) ? 1 : -1;
        return score;
    }
}

class Question extends Post {
    Set<String> tags = new HashSet<>();
    List<Answer> answers = new CopyOnWriteArrayList<>();
    Question(int id, User author, String content, Set<String> tags) {
        super(id, author, content);
        this.tags = tags;
    }
}

class Answer extends Post {
    Question question;
    Answer(int id, User author, String content, Question question) {
        super(id, author, content);
        this.question = question;
    }
}

class Comment extends Post {
    Comment(int id, User author, String content) { super(id, author, content); }
}

interface SearchStrategy {
    List<Question> search(List<Question> questions);
}

class KeyWordSearch implements SearchStrategy {
    List<String> keywords;
    KeyWordSearch(List<String> keywords) {this.keywords = keywords;}
    @Override
    public List<Question> search(List<Question> questions) {
        List<Question> res = new ArrayList<>();
        for (Question curr : questions) {
            for (String kw : keywords)
                if (curr.content.contains(kw)) {
                    res.add(curr);
                    break;
                }
        }
        return res;
    }
}

class TagSearch implements SearchStrategy {
    List<String> tags;
    TagSearch(List<String> tags) {this.tags = tags;}
    @Override
    public List<Question> search(List<Question> questions) {
        List<Question> res = new ArrayList<>();
        for (Question curr : questions) {
            for (String t : tags)
                if (curr.tags.contains(t)) {
                    res.add(curr);
                    break;
                }
        }
        return res;
    }
}

class StackOverflow {
    Map<Integer, User> users = new ConcurrentHashMap<>();
    Map<Integer, Post> posts = new ConcurrentHashMap<>();
    AtomicInteger nextId = new AtomicInteger(1);

    void addUser(User u) { users.put(u.id, u); }

    Question postQuestion(int userId, String content, Set<String> tags) {
        Question q = new Question(nextId.getAndIncrement(), users.get(userId), content, tags);
        posts.put(q.id, q);
        return q;
    }

    Answer postAnswer(int userId, int questionId, String content) {
        Question q = (Question) posts.get(questionId);
        Answer a = new Answer(nextId.getAndIncrement(), users.get(userId), content, q);
        q.answers.add(a);
        posts.put(a.id, a);
        return a;
    }

    void addComment(int userId, int postId, String content) {
        Comment c = new Comment(nextId.getAndIncrement(), users.get(userId), content);
        posts.get(postId).comments.add(c);
        posts.put(c.id, c);
    }

    void vote(int userId, int postId, VoteType type) {
        posts.get(postId).vote(userId, type);
    }

    // "all questions by a user" — the query you asked about, served by filtering (Option A)
    List<Question> questionsByUser(int userId) {
        List<Question> result = new ArrayList<>();
        for (Post p : posts.values())
            if (p instanceof Question && p.author.id == userId) result.add((Question) p);
        return result;
    }

    List<Question> search(List<SearchStrategy> filters) {
        List<Question> res = new ArrayList<>(posts.values().stream()
                .filter(v -> {
                    if (v instanceof Question) return true;
                    return false;
                })
                .map(v -> (Question) v)
                .toList());
        for (SearchStrategy filter : filters) {
            res = filter.search(res);
        }
        return res;
    }
}

public class Main {
    public static void main(String[] args) {
        StackOverflow so = new StackOverflow();
        User alice = new User(1, "Alice");
        User bob = new User(2, "Bob");
        so.addUser(alice); so.addUser(bob);

        Question q = so.postQuestion(1, "How does HashMap work?", new HashSet<>(List.of("java", "collections")));
        Answer a = so.postAnswer(2, q.id, "It uses buckets and hashing.");

        so.vote(1, a.id, VoteType.UP);    // Alice upvotes Bob's answer -> Bob +10
        so.vote(1, a.id, VoteType.UP);    // duplicate, no-op
        System.out.println("Bob's reputation: " + bob.reputation);   // 10

        so.vote(1, a.id, VoteType.DOWN);  // Alice changes to downvote -> undo +10, apply -2
        System.out.println("Bob's reputation: " + bob.reputation);   // -2
        System.out.println("Answer score: " + a.getVoteCount());     // -1


        List<Question> res = so.search(List.of(new KeyWordSearch(List.of("Map")), new TagSearch(List.of("java"))));
        for (Question question : res) {
            System.out.println(question.content);
        }
    }
}
