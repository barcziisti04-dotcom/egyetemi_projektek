#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <sys/wait.h>
#include <sys/types.h>

void addApplicant(void);
void listApplicants(void);
void deleteApplicant(void);
void modifyApplicant(void);
void countApplicants(int *komuvesCount, int *acsCount, int *burkoloCount, int *programozoCount);
void organizeTransport(void);


int main(){

    printf("\n###########\n");
    printf("# GO WEST #");
    printf("\n###########\n");
    
    
    char option = 0;

    
    while(option != '7'){ 

        printf("\nOpciok:\n\n");
        printf("1 - Adatfelvetel\n");
        printf("2 - Adat modositasa\n");
        printf("3 - Adat torlese\n");
        printf("4 - Adatok listazasa\n");
        printf("5 - Letszam ellenorzese\n");
        printf("6 - Fuvarszervezes\n");
        printf("7 - Kilepes\n"); 
        printf("\nIrja be az opcio sorszamat, majd nyomja meg az entert!\n");
        printf("Opcio: ");

        scanf(" %c", &option);
        while (getchar() != '\n');
    
        switch(option){
            case '1':
                addApplicant();
                break;
            case '2':
                modifyApplicant();
                break;
            case '3':
                deleteApplicant();
                break;
            case '4':
                listApplicants();
                break;
            case '5': {
                int k = 0, a = 0, b = 0, p = 0;
                countApplicants(&k, &a, &b, &p);
                break;
                }
            case '6':
                organizeTransport();
                break;
            case '7':
                printf("\nViszlat!\n\n");
                break;
            default:
                printf("Nincs ilyen opcio! probalja ujra!\n");
                break;
        }
    }

    return 0;
}

void addApplicant(){


    char option;

    char job[20] = ""; 
    char name[50];
    int age;
    char phoneNumber[20];

    printf("\nValasszon a szakmak kozul:\n\n");
    printf("1 - Komuves\n");
    printf("2 - Acs\n");
    printf("3 - Burkolo\n");
    printf("4 - Programozo\n");
    printf("5 - Megse\n");
    printf("\nValasszon szakmat!\n");
    printf("Opcio: ");

    scanf(" %c", &option);
    while (getchar() != '\n');
    
    switch(option){
        case '1':
            strcpy(job, "Komuves");
            break;
        case '2':
            strcpy(job, "Acs");
            break;
        case '3':
            strcpy(job, "Burkolo");
            break;
        case '4':
            strcpy(job, "Programozo");
            break;
        default:
            return;
    }

    printf("Add meg a jelentkezo nevet: ");
    scanf(" %49[^\n]", name);
    while (getchar() != '\n');

    printf("Add meg a jelentkezo eletkorat: ");
    scanf(" %d", &age);
    while (getchar() != '\n');
    
    printf("Add meg a jelentkezo telefonszamat: ");
    scanf(" %19[^\n]", phoneNumber);
    while (getchar() != '\n');


    FILE *fp = fopen("applicants.txt", "a");
    if (fp == NULL) {
        printf("Nem sikerult megnyitni a fajlt");
        return;
    }

    fprintf(fp, "%s,%s,%d,%s\n", job, name, age, phoneNumber);
    fclose(fp);

    printf("\n\nADAT SIKERESEN HOZZAADVA.\n");

}


void listApplicants(void) {

    FILE *fp = fopen("applicants.txt", "r");
    if (fp == NULL) {
        printf("Hiba: applicants.txt nem talalhato vagy ures.\n\n");
        return;
    }

    char option;
    char choice[20] = ""; 

    printf("\nMely szakma jelentkezoit listazzam?\n");
    printf("1 - Komuves\n");
    printf("2 - Acs\n");
    printf("3 - Burkolo\n");
    printf("4 - Programozo\n");
    printf("5 - Osszes\n");
    printf("\nSzakma sorszama: ");

    scanf(" %c", &option);
    while (getchar() != '\n');
    
    switch(option){
        case '1':
            strcpy(choice, "Komuves");
            break;
        case '2':
            strcpy(choice, "Acs");
            break;
        case '3':
            strcpy(choice, "Burkolo");
            break;
        case '4':
            strcpy(choice, "Programozo");
            break;
        case '5':
            strcpy(choice, "Osszes");
            break;
        default:
            return;
    }
    

    char line[256];
    int count = 0;

    while (fgets(line, sizeof(line), fp)) {

        char job[20];
        char name[50];
        char phone[20];
        int age;

        sscanf(line, "%19[^,],%49[^,],%d,%19[^\n]", job, name, &age, phone);

        if (strcmp(choice, "Osszes") == 0) {
            printf("\nSzakma: %s, Nev: %s, Eletkor: %d, Tel.:%s\n", job, name, age, phone);
            count++;
        } else if (strcmp(choice, job) == 0) {
            printf("\nSzakma: %s, Nev: %s, Eletkor: %d, Tel.:%s\n", job, name, age, phone);
            count++;
        }
    }

    fclose(fp);

    if (count == 0) {
        printf("Nincs mentett jelentkezo.\n\n");
    }
}

void deleteApplicant(void){
    char lines[100][256]; 

    FILE *fp = fopen("applicants.txt", "r");
    if (fp == NULL) {
        printf("Nem sikerult megnyitni a fajlt");
        return;
    }

    char line[256];
    int lineCount = 0;

    int choice;

    while (lineCount < 100 && fgets(lines[lineCount], 256, fp) != NULL) {
        lineCount++;
    }

    printf("\nValasszon a jelentkezok kozul:\n");

    for(int i = 0; i<lineCount; i++){
        printf("[%d] %s", (i + 1), lines[i]);
    }

    printf("\n[0] Megsem\n");

    printf("\nTorolni kivant jelentkezo sorszama: ");
    scanf(" %d", &choice);
    while (getchar() != '\n');

    if(choice == 0){
        fclose(fp);
        return;
    }

    choice -= 1;

    fclose(fp);


    FILE *newFile = fopen("applicants.txt", "w");
    if (newFile == NULL) {
        printf("Nem sikerult megnyitni a fajlt");
        return;
    }

    for (int i = 0; i < lineCount; i++) {
        if (i != choice) {
            fprintf(newFile, "%s", lines[i]); 
        }
    }

    fclose(newFile);

    printf("\n\nADAT SIKERESEN TOROLVE.\n");

}


void modifyApplicant(void){
    char lines[100][256]; 

    FILE *fp = fopen("applicants.txt", "r");
    if (fp == NULL) {
        printf("Nem sikerult megnyitni a fajlt");
        return;
    }

    char line[256];
    int lineCount = 0;

    int choice;

    while (lineCount < 100 && fgets(lines[lineCount], 256, fp) != NULL) {
        lineCount++;
    }

    printf("Jelentkezok:\n");

    for(int i = 0; i<lineCount; i++){
        printf("[%d] %s", (i + 1), lines[i]);
    }

    printf("\n[0] Megsem\n");

    printf("\nModositani kivant adat sorszama: ");
    scanf(" %d", &choice);
    while (getchar() != '\n');

    if(choice == 0){
        fclose(fp);
        return;
    }

    choice -= 1;

    fclose(fp);


    FILE *newFile = fopen("applicants.txt", "w");
    if (newFile == NULL) {
        printf("Nem sikerult megnyitni a fajlt");
        return;
    }

    for (int i = 0; i < lineCount; i++) {
        if (i != choice) {
            fprintf(newFile, "%s", lines[i]); 
        }
        else{
            printf("Modositani kivant adat: %s\n", lines[i]);

            char option;
            int doChange = 1;

            char job[20] = ""; 
            char name[50];
            int age;
            char phoneNumber[20];

            printf("Opciok:\n\n");
            printf("1 - Komuves\n");
            printf("2 - Acs\n");
            printf("3 - Burkolo\n");
            printf("4 - Programozo\n");
            printf("5 - Megse\n");
            printf("\nValasszon szakmat!\n");
            printf("Opcio: ");

            scanf(" %c", &option);
            while (getchar() != '\n');
            
            switch(option){
                case '1':
                    strcpy(job, "Komuves");
                    break;
                case '2':
                    strcpy(job, "Acs");
                    break;
                case '3':
                    strcpy(job, "Burkolo");
                    break;
                case '4':
                    strcpy(job, "Programozo");
                    break;
                default:
                    printf("Hibas bemenet");
                    return;
                    
            }
            
            printf("Add meg a jelentkezo nevet: ");
            scanf(" %49[^\n]", name);
            while (getchar() != '\n');

            printf("Add meg a jelentkezo eletkorat: ");
            scanf(" %d", &age);
            while (getchar() != '\n');
            
            printf("Add meg a jelentkezo telefonszamat: ");
            scanf(" %19[^\n]", phoneNumber);
            while (getchar() != '\n');

            fprintf(newFile, "%s,%s,%d,%s\n", job, name, age, phoneNumber);
        }
    }

    fclose(newFile);

    printf("\n\nADAT SIKERESEN MODOSITVA.\n");

}

void countApplicants(int *komuvesCount, int *acsCount, int *burkoloCount, int *programozoCount) {
    FILE *fp = fopen("applicants.txt", "r");
    if (fp == NULL) {
        printf("Hiba: applicants.txt nem talalhato vagy ures.\n\n");
        return;
    }

    *komuvesCount = 0;
    *acsCount = 0;
    *burkoloCount = 0;
    *programozoCount = 0;
    
    char line[256];
    char job[20];

    while (fgets(line, sizeof(line), fp)) {
        if (sscanf(line, "%19[^,]", job) == 1) {
            if (strcmp(job, "Komuves") == 0) {
                (*komuvesCount)++;
            } else if (strcmp(job, "Acs") == 0) {
                (*acsCount)++;
            } else if (strcmp(job, "Burkolo") == 0) {
                (*burkoloCount)++;
            } else if (strcmp(job, "Programozo") == 0) {
                (*programozoCount)++;
            }
        }
    }

    fclose(fp);

    printf("\n\nKomuves: %d\n", *komuvesCount);
    printf("Acs: %d\n", *acsCount);
    printf("Burkolo: %d\n", *burkoloCount);
    printf("Programozo: %d\n\n", *programozoCount);
    printf("Osszesen: %d\n\n", *komuvesCount + *acsCount + *burkoloCount + *programozoCount);
}


void organizeTransport() {
    int mostApplicants = 0;
    int secondMostApplicants = 0;

    char carJob[20];
    char busJob[20];

    int k = 0, a = 0, b = 0, p = 0;
    int appCount[] = {0, 0, 0, 0};
    char jobNames[][20] = {"Komuves", "Acs", "Burkolo", "Programozo"}; 

    int pipe_bus[2], pipe_car[2];
    int pipe_bus_back[2], pipe_car_back[2];

    if (pipe(pipe_bus) == -1 || pipe(pipe_car) == -1 || pipe(pipe_bus_back) == -1 || pipe(pipe_car_back) == -1) {
        perror("Pipe hiba");
        exit(EXIT_FAILURE);
    }

    pid_t bus_pid = fork();
    if (bus_pid < 0) { 
        perror("Fork hiba"); 
        exit(EXIT_FAILURE); 
    }

    if (bus_pid == 0) {
        //bus child
        close(pipe_bus[1]);
        close(pipe_bus_back[0]);
        close(pipe_car[0]);
        close(pipe_car[1]);
        close(pipe_car_back[0]);
        close(pipe_car_back[1]);

        int len;
        char nameBuffer[50];
        int passengers = 0;

        while (read(pipe_bus[0], &len, sizeof(int)) > 0) {
            read(pipe_bus[0], nameBuffer, len);
            nameBuffer[len] = '\0'; 
            printf("%s felszallt a buszra\n", nameBuffer);
            passengers++;
        }

        if (passengers > 0) {
            char msg[] = "Busz visszaert";
            int msgLen = strlen(msg) + 1;
            write(pipe_bus_back[1], &msgLen, sizeof(int));
            write(pipe_bus_back[1], msg, msgLen);
        }

        close(pipe_bus[0]);
        close(pipe_bus_back[1]);
        exit(EXIT_SUCCESS);
    }

    pid_t car_pid = fork();
    if (car_pid < 0) { perror("Fork hiba"); exit(EXIT_FAILURE); }

    if (car_pid == 0) {
        //car child
        close(pipe_car[1]);
        close(pipe_car_back[0]);
        close(pipe_bus[0]);
        close(pipe_bus[1]);
        close(pipe_bus_back[0]);
        close(pipe_bus_back[1]);

        int len; char nameBuffer[50];
        int passengers = 0;

        while (read(pipe_car[0], &len, sizeof(int)) > 0) {
            read(pipe_car[0], nameBuffer, len);
            nameBuffer[len] = '\0'; 
            printf("%s beszallt az autoba\n", nameBuffer);
            passengers++;
        }

        if (passengers > 0) {
            char msg[] = "Auto visszaert";
            int msgLen = strlen(msg) + 1;
            write(pipe_car_back[1], &msgLen, sizeof(int));
            write(pipe_car_back[1], msg, msgLen);
        }

        close(pipe_car[0]); close(pipe_car_back[1]);
        exit(EXIT_SUCCESS);
    }

    //parent
    close(pipe_bus[0]);
    close(pipe_car[0]); 
    close(pipe_bus_back[1]);
    close(pipe_car_back[1]);

    printf("\nJelentkezok letszama: \n");
    countApplicants(&k, &a, &b, &p);

    appCount[0] = k; appCount[1] = a; appCount[2] = b; appCount[3] = p;

    for (int i = 0; i < 4; i++) {
        if (appCount[i] > mostApplicants) {
            secondMostApplicants = mostApplicants;
            strcpy(carJob, busJob);
            mostApplicants = appCount[i];
            strcpy(busJob, jobNames[i]);
        } else if (appCount[i] > secondMostApplicants) {
            secondMostApplicants = appCount[i];
            strcpy(carJob, jobNames[i]);
        }
    }

    int sendBus = 0;
    int sendCar = 0;
    
    char jobForBus[20] = "";
    char jobForCar[20] = "";
    
    int busDeleteLimit = 0;
    int carDeleteLimit = 0;

    if (mostApplicants >= 5) {
        sendBus = 1;
        strcpy(jobForBus, busJob);
        
        if (mostApplicants >= 7) {
            busDeleteLimit = 7;
        } else {
            busDeleteLimit = mostApplicants;
        }

        if (secondMostApplicants >= 3) {
            sendCar = 1;
            strcpy(jobForCar, carJob);
            
            if (secondMostApplicants >= 4) {
                carDeleteLimit = 4;
            } else {
                carDeleteLimit = secondMostApplicants;
            }
        }
    } 
    else if (mostApplicants >= 3) {
        sendCar = 1;
        strcpy(jobForCar, busJob);
        
        if (mostApplicants >= 4) {
            carDeleteLimit = 4;
        } else {
            carDeleteLimit = mostApplicants;
        }

        sendBus = 0;
    }

    if (sendBus) {
        FILE *fp = fopen("applicants.txt", "r");
        if (fp) {
            char lines[100][256];
            int lineCount = 0;
            while (lineCount < 100 && fgets(lines[lineCount], 256, fp)) lineCount++;
            fclose(fp);

            FILE *newFile = fopen("applicants.txt", "w");
            for (int i = 0; i < lineCount; i++) {
                char job[20], name[50], phone[20];
                int age;
                sscanf(lines[i], "%19[^,],%49[^,],%d,%19[^\n]", job, name, &age, phone);

                if (strcmp(job, jobForBus) == 0 && busDeleteLimit > 0) {
                    int nameLen = strlen(name);
                    write(pipe_bus[1], &nameLen, sizeof(int));
                    write(pipe_bus[1], name, nameLen);
                    
                    //fprintf(newFile, "torolve: ");
                    busDeleteLimit--;
                }
                else{
                fprintf(newFile, "%s", lines[i]);
                }
            }
            fclose(newFile);
            printf("\nBusz elindult\n\n");
        }
    }
    else{
        printf("\nNincs eleg jelentkezo busz inditasahoz!\n\n");
    }

    if (sendCar) {
        FILE *fp = fopen("applicants.txt", "r");
        if (fp) {
            char lines[100][256];
            int lineCount = 0;
            while (lineCount < 100 && fgets(lines[lineCount], 256, fp)) lineCount++;
            fclose(fp);

            FILE *newFile = fopen("applicants.txt", "w");
            for (int i = 0; i < lineCount; i++) {
                char job[20], name[50], phone[20];
                int age;
                
                if (sscanf(lines[i], "%19[^,],%49[^,],%d,%19[^\n]", job, name, &age, phone) == 4) {
                    if (strcmp(job, jobForCar) == 0 && carDeleteLimit > 0) {
                        int nameLen = strlen(name);
                        write(pipe_car[1], &nameLen, sizeof(int));
                        write(pipe_car[1], name, nameLen);

                        //fprintf(newFile, "torolve: ");
                        carDeleteLimit--;
                    }
                }
                fprintf(newFile, "%s", lines[i]);
            }
            fclose(newFile);
            printf("\nAuto elindult\n");
        }
    }
    else{
        printf("\n\nNincs eleg jelentkezo auto inditasahoz\n");
    }

    close(pipe_bus[1]);
    close(pipe_car[1]);

    char msgBuffer[100];
    int len;

    if (read(pipe_bus_back[0], &len, sizeof(int)) > 0) {
        read(pipe_bus_back[0], msgBuffer, len);
        printf("\n%s", msgBuffer);
    }
    
    if (read(pipe_car_back[0], &len, sizeof(int)) > 0) {
        read(pipe_car_back[0], msgBuffer, len);
        printf("\n%s", msgBuffer);
    }

    close(pipe_bus_back[0]);
    close(pipe_car_back[0]);

    wait(NULL);
    wait(NULL);

    printf("\nFuvarszervezes kesz.\n");
}