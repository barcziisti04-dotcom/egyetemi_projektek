using System;
using System.Collections.Generic;
using System.Linq;
using System.Text;
using System.Threading.Tasks;



namespace LV4LXK_NagyBeadando
{
    public class Movie
    {
        public string title;
        public int length;
        public int price;

        public Movie(string title, int length, int price)
        {
            this.title = title;
            this.length = length;
            this.price = price;
        }

        public override string ToString()
        {
            return title;
        }
    }
}
