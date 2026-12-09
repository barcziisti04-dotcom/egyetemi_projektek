using System;
using System.Collections.Generic;
using System.Linq;
using System.Text;
using System.Threading.Tasks;

namespace LV4LXK_NagyBeadando
{
    public abstract class Guest
    {
        public string name;
        protected List<(Ticket, string)> tickets;

        public Guest(string name)
        {
            this.name = name;
            this.tickets = new List<(Ticket, string)>();
        }

        public abstract void Accept(ITicketPriceVisitor visitor, Ticket ticket);

        public double BuyTicket(Ticket ticket)
        {
            
            if (ticket.Event != null && ticket.Event.wasPresented)
            {
                Console.WriteLine("Event was already presented!");
                return -1;
            }

            if (ticket.status == TicketStatus.AVAILABLE)
            {
                ticket.status = TicketStatus.BOUGHT;
                this.tickets.Add((ticket, null));

                if (ticket.room.cinema.RegularGuests.Contains(this))
                {
                    if (ticket.room is VIPRoom)
                    {
                        return ticket.movie.price;
                    }
                    else
                    {
                        return ticket.movie.price * 0.6;
                    }
                }

                return ticket.Accept(this);
            }
            else if (ticket.status == TicketStatus.RESERVED)
            {
                foreach ((Ticket t, string ID) in tickets)
                {
                    if (t == ticket && ID == ticket.ticketID)
                    {
                        ticket.status = TicketStatus.BOUGHT;

                        if (ticket.room.cinema.RegularGuests.Contains(this))
                        {
                            if (ticket.room is VIPRoom)
                            {
                                return ticket.movie.price;
                            }
                            else
                            {
                                return ticket.movie.price * 0.6;
                            }
                        }

                        return ticket.Accept(this);
                    }
                }
            }

            return -1;
        }

        public bool ReserveTicket(Ticket ticket)
        {
            if (ticket.status == TicketStatus.AVAILABLE)
            {
                Random random = new Random();
                string generatedID = this.name + random.Next(1000, 10000).ToString();

                ticket.status = TicketStatus.RESERVED;
                ticket.ticketID = generatedID;

                this.tickets.Add((ticket, generatedID));

                return true;
            }
            else return false;
        }

        public void RemoveReservation(Ticket ticket)
        {
            string IDToRemove = null;
            foreach ((Ticket t, string ID) in tickets)
            {
                if (t == ticket)
                {
                    IDToRemove = ID;
                    break;
                }
            }

            ticket.status = TicketStatus.AVAILABLE;
            ticket.ticketID = null;

            this.tickets.Remove((ticket, IDToRemove));
        }
    }

    public class ChildGuest : Guest
    {
        public ChildGuest(string name) : base(name) { }

        public override void Accept(ITicketPriceVisitor visitor, Ticket ticket)
        {
            visitor.Visit(this, ticket);
        }
    }

    public class StudentGuest : Guest
    {
        public StudentGuest(string name) : base(name) { }

        public override void Accept(ITicketPriceVisitor visitor, Ticket ticket)
        {
            visitor.Visit(this, ticket);
        }
    }

    public class AdultGuest : Guest
    {
        public AdultGuest(string name) : base(name) { }

        public override void Accept(ITicketPriceVisitor visitor, Ticket ticket)
        {
            visitor.Visit(this, ticket);
        }
    }

    public class PensionerGuest : Guest
    {
        public PensionerGuest(string name) : base(name) { }

        public override void Accept(ITicketPriceVisitor visitor, Ticket ticket)
        {
            visitor.Visit(this, ticket);
        }
    }
}