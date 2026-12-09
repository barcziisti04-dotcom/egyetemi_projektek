using System;
using System.Collections.Generic;
using System.Linq;
using System.Text;
using System.Threading.Tasks;


namespace LV4LXK_NagyBeadando
{
    class Program
    {
        static void Main(string[] args)
        {

            Console.WriteLine("Adja meg a mozi nevét: ");
            string cinemaName = Console.ReadLine();
            Console.WriteLine("Adja meg a filmeket tartalmazó fájl nevét: ");
            string moviesFileName = Console.ReadLine();

            if (!File.Exists(moviesFileName))
            {
                Console.WriteLine("A fájl nem található");
                return;
            }

            Console.WriteLine("Adja meg a termeket tartalmazó fájl nevét: ");
            string roomsFileName = Console.ReadLine();

            if (!File.Exists(roomsFileName))
            {
                Console.WriteLine("A fájl nem található");
                return;
            }


            string[] movies = File.ReadAllLines(moviesFileName);
            string[] rooms = File.ReadAllLines(roomsFileName);

            


            Cinema cinema = new Cinema(cinemaName);

            foreach (var movie in movies)
            {
                string[] movieData = movie.Split(',');
                string title = movieData[0];
                int length = int.Parse(movieData[1]);
                int price = int.Parse(movieData[2]);

                cinema.AddMovie(new Movie(title,length,price));
            }

            foreach (var room in rooms)
            {
                string[] roomData = room.Split(' ');
                string title = roomData[0];
                int rows = int.Parse(roomData[1]);
                int cols = int.Parse(roomData[2]);

                cinema.AddRoom(title, rows, cols);
            }

            foreach(var room in cinema.Rooms)
            {
                Console.WriteLine(room);
            }
            
            foreach(var movie in cinema.Movies)
            {
                Console.WriteLine(movie);
            }


        }
    }
}