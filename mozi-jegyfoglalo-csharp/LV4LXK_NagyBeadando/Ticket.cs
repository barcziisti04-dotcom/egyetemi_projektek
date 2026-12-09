using System;
using System.Collections.Generic;
using System.Linq;
using System.Text;
using System.Threading.Tasks;

namespace LV4LXK_NagyBeadando
{
    public enum TicketStatus
    {
        AVAILABLE,
        RESERVED,
        BOUGHT
    }

    public class Ticket
    {
        public Room room;
        public Movie movie;
        private int row;
        private int col;
        public TicketStatus status;
        public string ticketID {  get; set; }
        private Guest reservedby;
        public Event Event;

        public Ticket(Room room, int row, int col, string ticketID, Movie movie)
        {
            this.room = room;
            this.row = row;
            this.col = col;
            this.status = TicketStatus.AVAILABLE;
            this.ticketID = ticketID;
            this.reservedby = null;
            this.movie = movie;
            this.Event = null;
        }


        public double Accept(Guest guest)
        {
            ITicketPriceVisitor visitor = new TicketPriceVisitor();
            guest.Accept(visitor, this);
            return visitor.GetPrice();
        }
    }
}