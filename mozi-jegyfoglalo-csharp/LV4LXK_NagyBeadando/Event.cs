using System;
using System.Collections.Generic;
using System.Linq;
using System.Text;
using System.Threading.Tasks;

namespace LV4LXK_NagyBeadando
{
    public class Event
    {
        public Movie movie;
        private Room room;
        public DateTime startTime;
        public Ticket[][] tickets { get; }
        public bool wasPresented;

        public Event(Movie movie, DateTime startTime, Ticket[][] tickets, Room room)
        {
            this.movie = movie;
            this.startTime = startTime;
            this.tickets = tickets;
            this.wasPresented = false;
            this.room = room;
        }

        public void PresentMovie()
        {
            this.wasPresented = true;
        }

        public (int, int, int) BoughtReservedAvailable()
        {
            int bought = 0;
            int reserved = 0;
            int available = 0;
            foreach (Ticket[] row in tickets)
            {
                foreach (Ticket t in row)
                {
                    if (t.status == TicketStatus.BOUGHT)
                    {
                        bought++;
                    }
                    else if (t.status == TicketStatus.RESERVED)
                    {
                        reserved++;
                    }
                    else if (t.status == TicketStatus.AVAILABLE)
                    {
                        available++;
                    }
                }
            }

            return (bought, reserved, available);
        }

        public override string ToString()
        {
            return this.movie.title + " " + this.startTime;
        }
    }
}