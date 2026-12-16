package part5.lowlevel

/**
 * Exercises
 *  1. Read the movies JSON as a RDD of the provided case class, `Movie`
 *  1. Show the distinct genres as an RDD.
 *  1. Select all the movies in the Drama genre with IMDB rating > 6.
 *  1. Show the average rating of movies by genre
 */
object RDDsExercises {

  case class Movie(title: String, genre: String, rating: Double)

}
