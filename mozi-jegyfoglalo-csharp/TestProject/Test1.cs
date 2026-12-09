using LV4LXK_NagyBeadando;


namespace TestProject
{
    [TestClass]
    public sealed class Test1
    {

        Cinema cinema = new Cinema("Test Cinema");
        Movie testMovie1 = new Movie("Cím", 90, 1000);
        Movie testMovie2 = new Movie("Cím2", 20, 500);
        ChildGuest childTest = new ChildGuest("Child");
        AdultGuest adultTest = new AdultGuest("Adult");
        StudentGuest studetnTest = new StudentGuest("Student");
        PensionerGuest pensionerTest = new PensionerGuest("Pensioner");

        

        [TestMethod]
        public void TestAddMovie()
        {
            cinema.AddMovie(testMovie1);
            cinema.AddMovie(testMovie2);


            Assert.IsTrue(cinema.Movies.Contains(testMovie1));
            Assert.IsTrue(cinema.Movies.Contains(testMovie2));

        }
        [TestMethod]
        public void TestCreateEvent()
        {
            cinema.AddMovie(testMovie1);
            cinema.AddMovie(testMovie2);

            cinema.AddRoom("small", 5, 5);
            cinema.AddRoom("large", 5, 5);
            cinema.AddRoom("vip", 5, 5);

            Assert.IsTrue(cinema.CreateEvent(testMovie1, new DateTime(2025, 6, 8, 19, 0, 0), cinema.Rooms.ElementAt(0)));
            Assert.IsFalse(cinema.CreateEvent(testMovie1, new DateTime(2025, 6, 8, 19, 30, 0), cinema.Rooms.ElementAt(0)));
            Assert.IsTrue(cinema.CreateEvent(testMovie1, new DateTime(2025, 6, 8, 19, 30, 0), cinema.Rooms.ElementAt(1)));

        }

        [TestMethod]
        public void TestBuyTicket()
        {
            cinema.AddMovie(testMovie1);
            cinema.AddMovie(testMovie2);

            cinema.AddRoom("small", 5, 5);
            cinema.AddRoom("large", 5, 5);
            cinema.AddRoom("vip", 5, 5);

            cinema.CreateEvent(testMovie1, new DateTime(2025, 6, 8, 19, 30, 0), cinema.Rooms.ElementAt(0));
            cinema.CreateEvent(testMovie1, new DateTime(2025, 6, 8, 19, 30, 0), cinema.Rooms.ElementAt(1));



            Assert.AreEqual(600, childTest.BuyTicket(cinema.Rooms.ElementAt(0).Events[0].tickets[0][0]));
            Assert.AreEqual(-1, childTest.BuyTicket(cinema.Rooms.ElementAt(0).Events[0].tickets[0][0]));

            
            Assert.AreEqual(800, childTest.BuyTicket(cinema.Rooms.ElementAt(1).Events[0].tickets[0][0]));
            cinema.MakeRegularGuest(childTest);
            Assert.AreEqual(600, childTest.BuyTicket(cinema.Rooms.ElementAt(1).Events[0].tickets[0][1]));


            childTest.ReserveTicket(cinema.Rooms.ElementAt(0).Events[0].tickets[0][2]);
            Assert.AreEqual(-1, adultTest.BuyTicket(cinema.Rooms.ElementAt(0).Events[0].tickets[0][2]));
            Assert.AreEqual(600, childTest.BuyTicket(cinema.Rooms.ElementAt(0).Events[0].tickets[0][2]));


        }
        
        [TestMethod]
        public void TestReserveTicket()
        {
            cinema.AddMovie(testMovie1);
            cinema.AddMovie(testMovie2);

            cinema.AddRoom("small", 5, 5);
            cinema.AddRoom("large", 5, 5);
            cinema.AddRoom("vip", 5, 5);

            cinema.CreateEvent(testMovie1, new DateTime(2025, 6, 8, 19, 30, 0), cinema.Rooms.ElementAt(0));
            cinema.CreateEvent(testMovie1, new DateTime(2025, 6, 8, 19, 30, 0), cinema.Rooms.ElementAt(1));



            Assert.IsTrue(childTest.ReserveTicket(cinema.Rooms.ElementAt(0).Events[0].tickets[0][0]));
            Assert.IsFalse(childTest.ReserveTicket(cinema.Rooms.ElementAt(0).Events[0].tickets[0][0]));

            childTest.RemoveReservation(cinema.Rooms.ElementAt(0).Events[0].tickets[0][0]);
            Assert.IsTrue(childTest.ReserveTicket(cinema.Rooms.ElementAt(0).Events[0].tickets[0][0]));

        }
        
        
        [TestMethod]
        public void TestMostWatchedMovie()
        {
            cinema.AddMovie(testMovie1);
            cinema.AddMovie(testMovie2);

            cinema.AddRoom("small", 5, 5);
            cinema.AddRoom("large", 5, 5);
            cinema.AddRoom("vip", 5, 5);

            cinema.CreateEvent(testMovie1, new DateTime(2025, 6, 8, 19, 30, 0), cinema.Rooms.ElementAt(0));
            cinema.CreateEvent(testMovie1, new DateTime(2025, 6, 7, 19, 30, 0), cinema.Rooms.ElementAt(0));
            cinema.CreateEvent(testMovie1, new DateTime(2025, 6, 6, 19, 30, 0), cinema.Rooms.ElementAt(1));
            cinema.CreateEvent(testMovie1, new DateTime(2025, 6, 8, 19, 30, 0), cinema.Rooms.ElementAt(1));
            
            cinema.CreateEvent(testMovie2, new DateTime(2025, 5, 6, 19, 30, 0), cinema.Rooms.ElementAt(0));
            cinema.CreateEvent(testMovie2, new DateTime(2025, 5, 8, 19, 30, 0), cinema.Rooms.ElementAt(1));



            cinema.Rooms.ElementAt(0).Events.ElementAt(2).PresentMovie();

            Assert.AreEqual(testMovie2, cinema.MostWatchedMovie());

            cinema.Rooms.ElementAt(0).Events.ElementAt(0).PresentMovie();
            cinema.Rooms.ElementAt(0).Events.ElementAt(1).PresentMovie();
            cinema.Rooms.ElementAt(1).Events.ElementAt(0).PresentMovie();
            cinema.Rooms.ElementAt(1).Events.ElementAt(1).PresentMovie();
            cinema.Rooms.ElementAt(1).Events.ElementAt(2).PresentMovie();

            Assert.AreEqual(testMovie1, cinema.MostWatchedMovie());

        }


        [TestMethod]
        public void TestTicketSales()
        {
            cinema.AddMovie(testMovie1);
            cinema.AddMovie(testMovie2);

            cinema.AddRoom("small", 5, 5);
            cinema.AddRoom("large", 5, 5);
            cinema.AddRoom("vip", 5, 5);

            cinema.CreateEvent(testMovie1, new DateTime(2025, 6, 8, 19, 30, 0), cinema.Rooms.ElementAt(0));


            Assert.AreEqual(600, childTest.BuyTicket(cinema.Rooms.ElementAt(0).Events[0].tickets[0][1]));
            Assert.AreEqual(600, childTest.BuyTicket(cinema.Rooms.ElementAt(0).Events[0].tickets[0][2]));
            Assert.AreEqual(600, childTest.BuyTicket(cinema.Rooms.ElementAt(0).Events[0].tickets[1][0]));
            Assert.AreEqual(600, childTest.BuyTicket(cinema.Rooms.ElementAt(0).Events[0].tickets[1][1]));

            Assert.IsTrue(childTest.ReserveTicket(cinema.Rooms.ElementAt(0).Events[0].tickets[2][1]));
            Assert.IsTrue(childTest.ReserveTicket(cinema.Rooms.ElementAt(0).Events[0].tickets[2][2]));

            Assert.AreEqual((4,2,19), cinema.Rooms.ElementAt(0).Events[0].BoughtReservedAvailable());



        }
    }
}
