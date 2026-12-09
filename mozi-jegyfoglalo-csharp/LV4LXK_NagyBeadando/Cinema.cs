using System;
using System.Collections.Generic;
using System.Linq;
using System.Text;
using System.Threading.Tasks;


namespace LV4LXK_NagyBeadando
{
    public class Cinema
    {
        public string name;
        public List<Room> Rooms { get; }
        public List<Movie> Movies { get; }
        public List<Guest> RegularGuests { get; }

        public Cinema(string name)
        {
            this.name = name;
            this.Rooms = new List<Room>();
            this.Movies = new List<Movie>();
            this.RegularGuests = new List<Guest>();
        }

        public void AddRoom(string type, int rows, int cols)
        {
            switch (type.ToLower())
            {
                case "small":
                    this.Rooms.Add(new SmallRoom(rows, cols, this));
                    break;
                case "medium":
                    this.Rooms.Add(new MediumRoom(rows, cols, this));
                    break;
                case "large":
                    this.Rooms.Add(new LargeRoom(rows, cols, this));
                    break;
                case "vip":
                    this.Rooms.Add(new VIPRoom(rows, cols, this));
                    break;
                default:
                    throw new ArgumentException("Invalid room type");
            }
        }

        public void RemoveRoom(Room room)
        {
            this.Rooms.Remove(room);
        }

        public bool CreateEvent(Movie movie, DateTime startTime1, Room room)
        {
            DateTime endTime1 = startTime1.AddMinutes(movie.length);
            if (this.Movies.Contains(movie))
            {
                foreach (Event e in room.Events)
                {
                    DateTime startTime2 = e.startTime;
                    DateTime endTime2 = startTime2.AddMinutes(e.movie.length);
                    if (!((startTime1 < startTime2 && endTime1 < startTime2) || (startTime1 > endTime2)))
                    {
                        return false;
                    }
                }

                Ticket[][] eventTickets = new Ticket[room.rows][];

                for (int i = 0; room.rows > i; i++)
                {
                    eventTickets[i] = new Ticket[room.cols];

                    for (int j = 0; room.cols > j; j++)
                    {
                        eventTickets[i][j] = new Ticket(room, i + 1, j + 1, null, movie);
                    }
                }

                Event newEvent = new Event(movie, startTime1, eventTickets, room);
                
                foreach (Ticket[] row in eventTickets)
                {
                    foreach (Ticket ticket in row)
                    {
                        ticket.Event = newEvent;
                    }
                }

                room.Events.Add(newEvent);

                return true;
            }

            return false;
        }

        public void AddMovie(Movie movie)
        {
            Movies.Add(movie);
        }

        public void MakeRegularGuest(Guest guest)
        {
            RegularGuests.Add(guest);
        }

        public Movie MostWatchedMovie()
        {
            Movie mostWatched = null;
            int timesWatched = 0;
            int maxTimesWatched = 0;
            foreach (Movie movie in Movies)
            {
                foreach (Room room in Rooms)
                {
                    foreach (Event e in room.Events)
                    {
                        if (e.movie == movie && e.wasPresented == true)
                        {
                            timesWatched++;
                        }
                    }
                }
                if (timesWatched > maxTimesWatched)
                {
                    maxTimesWatched = timesWatched;
                    mostWatched = movie;
                }
                timesWatched = 0;
            }

            return mostWatched;
        }
    }
}