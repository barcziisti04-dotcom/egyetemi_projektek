const start = document.querySelector("#start");
const minObject = document.querySelector("#min");
const secObject = document.querySelector("#sec");
const game = document.querySelector("#game");
const menu = document.querySelector("#menu");
const nameDiv = document.querySelector("#good-luck");

let runTimer = true;

let round = 1;

const stationsTable = document.querySelector("#stationsTable");

const table = document.querySelectorAll("td");


const map = document.querySelector("#map");
const ctx = map.getContext("2d");
let strokeColor;
   

const finishedLines = [];
let pickedCards = [];
const connectedStations = [];


let firstSelected;
let secondSelectedable = false;

const currentLineObj = document.querySelector("#currentLine");

let currentLine;
let canDraw = false;

function drawClicked(e){
    if(!e.target.matches("span") || !canDraw){
        return;
    }
    let clicked = e.target;
    let clickedStation = stations.find(e => e.id === Number(clicked.dataset.id));
    
    console.log(clickedStation);
    if(!secondSelectedable){
        firstSelected = clicked;
        secondSelectedable = true;
        firstSelected.classList.add("selected-station");
    }
    else{
        let firstSelectedStation = stations.find(e => e.id === Number(firstSelected.dataset.id));
        if(firstSelected === clicked){
            secondSelectedable = false;
            firstSelected.classList.remove("selected-station");
            return;
        }
        if(checkGrid(firstSelected.dataset.id, clicked.dataset.id) &&
                        (clickedStation.type === cardLetter.innerHTML ||
                        clickedStation.type === "?" ||
                        cardLetter.innerHTML === "?"
                     ) &&
                     checkIfEndpoint(firstSelectedStation) &&
                     checkCircle(clickedStation)
                    ){
            colorLine(firstSelected.dataset.id, clicked.dataset.id);
            canDraw = false;

            connectedStations.push({"line": currentLine, "stationArray": [firstSelectedStation, clickedStation]})

            
        }
        secondSelectedable = false;
        firstSelected.classList.remove("selected-station");

        
    }
}


function checkIfEndpoint(a){
    let count = 0;
    for(connection of connectedStations){
        if(connection.line === currentLine){
            if(connection.stationArray.includes(a)){
                count++;
            }
        }
    }

    if(count === 1 || (count === 0 && currentLine.start === a.id)){
        return true;
    }
    else{
        return false;
    }
}

function checkCircle(a){
    for(connection of connectedStations){
        if(connection.line === currentLine){
            if(connection.stationArray.includes(a)){
                return false;
            }
        }
    }
    return true;
}


let roundsLeft = 8;
let  cardsLeft = 10;
let tempDeck = [...cards];
const cardLetter = document.querySelector("#cardLetter");
const cardPlatform = document.querySelector("#cardPlatform");
const pickCard = document.querySelector("#pickCard");

pickCard.addEventListener("click", flipCard);

function flipCard(){
    canDraw = true;
    if(roundsLeft === 0){
        nextRound();
        return;
    }
    let rand = random(0,(cardsLeft - 1))
    let pickedCard = tempDeck[rand];
    tempDeck.splice(rand, 1);

    cardLetter.innerHTML = pickedCard.type;
    cardPlatform.innerHTML = pickedCard.p;

    roundsLeft--;
    cardsLeft--;

    if(roundsLeft === 0){
        pickCard.innerHTML = "Új forduló";
    }
    
    
}

function nextRound(){
    if(round === 4){
        pickCard.innerHTML = "Játék vége";
        runTimer = false;
        return;
    }
    roundsLeft = 8;
    cardsLeft = 10;
    tempDeck = [...cards];
    round++;
    
    currentLine = getRandomLine();

    strokeColor = currentLine.color;
    currentLineObj.innerHTML += "<span class='"+ currentLine.name +"'>" + round + ". " + currentLine.name + "</span>"+ "<br>"
    cardLetter.innerHTML = "";
    cardPlatform.innerHTML = "";
    pickCard.innerHTML = "Kártya húzása";

}

function checkGrid(firstID, secondID){
    const firstRow = stations[firstID].x;
    const firstCol = stations[firstID].y;
    const secondRow = stations[secondID].x;
    const secondCol = stations[secondID].y;

    if(firstRow === secondRow ||
        firstCol === secondCol ||
        (firstRow - firstCol) === (secondRow - secondCol) ||
        (firstRow + firstCol) === (secondRow + secondCol)

    ){
        return true;
    }
    else{
        return false;
    }
}

stationsTable.addEventListener("click", drawClicked);
start.addEventListener("click", startGame);



function startGame(){
    const inputName = document.querySelector("#name");
    menu.classList.add("hidden");
    game.classList.remove("hidden");
    nameDiv.innerHTML = "Hajrá, " + inputName.value + "!";
    timer();
    initGame();


    currentLine = getRandomLine();
    strokeColor = currentLine.color;
    currentLineObj.classList.add(currentLine.name)
    currentLineObj.innerHTML +=  "<span class='"+ currentLine.name +"'>" + round + ". " + currentLine.name + "</span>" + "<br>";


}


function getRandomLine(){
    success = false;
    let line = lines[random(0,3)];
    while(!success){
        if(!finishedLines.includes(line)){
            finishedLines.push(line);
            success = true;
        }
        else{
            line = lines[random(0,3)];
        }
    }
    return line;
}

function timer(){
    if(runTimer === false){
        return;
    }
    let sec = Number(secObject.innerHTML);
    let min = Number(minObject.innerHTML);

    sec++;

    if(sec === 60){
        min++;
        sec = 0;
    }


    let minString = min;
    let secString = sec;

    if(min < 10){
        minString = "0" + min;
    }
    if(sec < 10){
        secString = "0" + sec;
    }
    minObject.innerHTML = minString;
    secObject.innerHTML = secString;



    setTimeout(timer, 1000)

}

function colorLine(startID, endID){
    let startRow = 25 + (stations[startID].x * 50);
    let startCol = 25 + (stations[startID].y * 50);
    let endRow = 25 + (stations[endID].x * 50);
    let endCol = 25 + (stations[endID].y * 50);




    ctx.beginPath();
    ctx.strokeStyle = strokeColor;
    ctx.moveTo(startRow,startCol);
    ctx.lineTo(endRow,endCol);
    ctx.stroke();
}



function initGame(){

    ctx.strokeStyle = "lightgray";
    ctx.lineWidth = 10;



    let midX = 25;
    let midY = 25;

    let topX = 0;
    let bottom = 50;
    let left = 0;
    let right = 50;

    for(let i = 0; i < 10; i++){
        for(let y = 0; y < 10; y++){
            
            ctx.moveTo(midX,midY);
            ctx.lineTo(topX,left);
            ctx.moveTo(midX,midY);
            ctx.lineTo(topX,right);
            ctx.moveTo(midX,midY);
            ctx.lineTo(bottom,left);
            ctx.moveTo(midX,midY);
            ctx.lineTo(bottom,right);

            
            ctx.moveTo(midY,topX);
            ctx.lineTo(midY,bottom);
            ctx.moveTo(left,midX);
            ctx.lineTo(right,midX);


            ctx.stroke();

            midX += 50;
            topX += 50;
            bottom += 50;
        }
        midX = 25;
        topX = 50;
        bottom = 0;
        midY += 50;
        left += 50;
        right += 50;
    }

    let stationsIndex = 0;
    for(let cell of table){
        
        
        if(cell.dataset.x == stations[stationsIndex].y && cell.dataset.y == stations[stationsIndex].x){
            cell.innerHTML = "<span data-id='" + stations[stationsIndex].id + "'>" + "" + stations[stationsIndex].type + "</span>";
            stationsIndex++;
        }
    }

    
}

function random(a, b) {
    return Math.floor(Math.random() * (b - a + 1)) + a;
}