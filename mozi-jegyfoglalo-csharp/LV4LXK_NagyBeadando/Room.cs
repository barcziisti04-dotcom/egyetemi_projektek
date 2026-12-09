using System;
using System.Collections.Generic;
using System.Linq;
using System.Text;
using System.Threading.Tasks;

namespace LV4LXK_NagyBeadando
{
    public abstract class Room
    {
        public int rows;
        public int cols;
        public Cinema cinema;
        public List<Event> Events;

        public Room(int rows, int cols, Cinema cinema)
        {
            this.rows = rows;
            this.cols = cols;
            this.cinema = cinema;
            this.Events = new List<Event>();
        }

        public abstract void Accept(ITicketPriceVisitor visitor, Guest guest, Ticket ticket);
    }

    public class SmallRoom : Room
    {
        public SmallRoom(int rows, int cols, Cinema cinema) : base(rows, cols, cinema) { }

        public override void Accept(ITicketPriceVisitor visitor, Guest guest, Ticket ticket)
        {
            visitor.Visit(this, guest, ticket);
        }

        public override string ToString()
        {
            return "Small Room";
        }
    }

    public class MediumRoom : Room
    {
        public MediumRoom(int rows, int cols, Cinema cinema) : base(rows, cols, cinema) { }

        public override void Accept(ITicketPriceVisitor visitor, Guest guest, Ticket ticket)
        {
            visitor.Visit(this, guest, ticket);
        }

        public override string ToString()
        {
            return "Medium Room";
        }
    }

    public class LargeRoom : Room
    {
        public LargeRoom(int rows, int cols, Cinema cinema) : base(rows, cols, cinema) { }

        public override void Accept(ITicketPriceVisitor visitor, Guest guest, Ticket ticket)
        {
            visitor.Visit(this, guest, ticket);
        }

        public override string ToString()
        {
            return "Large Room";
        }
    }

    public class VIPRoom : Room
    {
        public VIPRoom(int rows, int cols, Cinema cinema) : base(rows, cols, cinema) { }

        public override void Accept(ITicketPriceVisitor visitor, Guest guest, Ticket ticket)
        {
            visitor.Visit(this, guest, ticket);
        }

        public override string ToString()
        {
            return "VIP Room";
        }
    }
}