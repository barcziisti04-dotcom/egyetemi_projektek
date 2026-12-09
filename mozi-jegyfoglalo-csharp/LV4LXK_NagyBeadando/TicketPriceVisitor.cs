using System;
using System.Collections.Generic;
using System.Linq;
using System.Text;
using System.Threading.Tasks;

namespace LV4LXK_NagyBeadando
{
    public interface ITicketPriceVisitor
    {
        void Visit(ChildGuest guest, Ticket ticket);
        void Visit(StudentGuest guest, Ticket ticket);
        void Visit(AdultGuest guest, Ticket ticket);
        void Visit(PensionerGuest guest, Ticket ticket);

        void Visit(SmallRoom room, Guest guest, Ticket ticket);
        void Visit(MediumRoom room, Guest guest, Ticket ticket);
        void Visit(LargeRoom room, Guest guest, Ticket ticket);
        void Visit(VIPRoom room, Guest guest, Ticket ticket);

        double GetPrice();
    }

    public class TicketPriceVisitor : ITicketPriceVisitor
    {
        private double price;
        private Ticket ticket;

        public void Visit(ChildGuest guest, Ticket ticket)
        {
            this.ticket = ticket;
            ticket.room.Accept(this, guest, ticket);
        }

        public void Visit(StudentGuest guest, Ticket ticket)
        {
            this.ticket = ticket;
            ticket.room.Accept(this, guest, ticket);
        }

        public void Visit(AdultGuest guest, Ticket ticket)
        {
            this.ticket = ticket;
            ticket.room.Accept(this, guest, ticket);
        }

        public void Visit(PensionerGuest guest, Ticket ticket)
        {
            this.ticket = ticket;
            ticket.room.Accept(this, guest, ticket);
        }

        public void Visit(SmallRoom room, Guest guest, Ticket ticket)
        {
            int basePrice = ticket.movie.price;
            double discount = 0.0;

            if (guest is ChildGuest) discount = 0.4;
            else if (guest is StudentGuest) discount = 0.2;
            else if (guest is AdultGuest) discount = 0.0;
            else if (guest is PensionerGuest) discount = 0.3;

            this.price = basePrice * (1 - discount);
        }

        public void Visit(MediumRoom room, Guest guest, Ticket ticket)
        {
            int basePrice = ticket.movie.price;
            double discount = 0.0;

            if (guest is ChildGuest) discount = 0.3;
            else if (guest is StudentGuest) discount = 0.3;
            else if (guest is AdultGuest) discount = 0.05;
            else if (guest is PensionerGuest) discount = 0.2;

            this.price = basePrice * (1 - discount);
        }

        public void Visit(LargeRoom room, Guest guest, Ticket ticket)
        {
            int basePrice = ticket.movie.price;
            double discount = 0.0;

            if (guest is ChildGuest) discount = 0.2;
            else if (guest is StudentGuest) discount = 0.4;
            else if (guest is AdultGuest) discount = 0.1;
            else if (guest is PensionerGuest) discount = 0.2;

            this.price = basePrice * (1 - discount);
        }

        public void Visit(VIPRoom room, Guest guest, Ticket ticket)
        {
            int basePrice = ticket.movie.price;
            double discount = 0.0;

            if (guest is ChildGuest) discount = 0.0;
            else if (guest is StudentGuest) discount = 0.0;
            else if (guest is AdultGuest) discount = 0.05;
            else if (guest is PensionerGuest) discount = 0.0;

            this.price = basePrice * (1 - discount);
        }

        public double GetPrice()
        {
            return this.price;
        }
    }
}
