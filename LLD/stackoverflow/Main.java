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

Classes and entities
    User:
        id, name
        List<Post>
        int reputation

    abstract class or interface Post:

        Question:
            List<Post> comments
            List<String> tags
            int votes

        Answer:
            List<Post> comments
            int votes

        Comment:
            List<Post> comment replies
            String content
            int votes

    StackOverflow: // main orchestrator
        List<User>

        postQuestion(user, question)
        addAnswer(user, question, answer)
        addComment(user, question/answer)
        upVote(user, question/answer)
        downVote()


 */

public class Main {
    public static void main(String[] args) {

    }
}

