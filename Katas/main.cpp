#include <iostream>
#include <array>
#include <map>
#include <vector>
#include <regex>

using namespace std;

int perimeter_sequence(int a, int b); // level 7 kata, call to func commented out in main(), 7/30
int solution(int n); // level 5 kata, 'multiples of 3 or 5', call to func commented out in main(), 7/31
string rot13(const string& str); // level 5 kata, ROT13, 8/3
bool valid_braces(const string &braces); //level 6 kata, valid braces, 8/3
int countSmileys(vector<string> arr); //level 6 kata, Count Smileys, 8/4
vector<vector<int>> multiplication_table(int n); //level 6 kata, multiplication table of N, 8/4
void printTable(vector<vector<int>> table); //helper function for printing table (in 2 dimensional vector format)

int main() {

    // KATAS
    //cout << "Perimiter for N=1,2,3,4 for A=1 " << perimeter_sequence(1,1) << ", " << perimeter_sequence(1,2) << ", " << perimeter_sequence(1,3) << ", " << perimeter_sequence(1,4) << endl;
    // cout << "Multiples of 3 or 5 below N (10): " << solution(2) << endl;
    //string hey = "EBG13 rknzcyr. N";
    //cout << rot13(hey) << endl;
    //countSmileys({":)", ":(", ":D", ":O", ":;"});
    //multiplication_table(5);

    return 0;
}

int perimeter_sequence(int a, int n) { // lvl 7 - 7/30
    return 4*a*n;
}

int solution(int n) { //level 5 kata, multiples of 3 or 5
    int total = 0;
    if (n < 4){ return 0;} //fixed edge case where n<4
    for (int i = 0; i < n; i++) {
        if (i*3 >= n && i*5 >= n) {
            return total;
        }
        if (i*3%5!=0) {
            total += (i*3);
        }
        if (i*5 < n) {
            total += (i*5);
        }
    }
}

int BestSolution(int number) // this is the best solution for the solution i wrote above, this is much better. // level 5, multiples of 3 or 5
{
    int sum = 0;
    for (int n = 3; n < number; n++) {
        if ((n%3 == 0) || (n%5 == 0))
            sum += n;
    }
    return sum;
}

//!!!!!!!!!!!!!!!!!!! NOTE!!!!! -- THIS KATA SOLUTION IS NOT EFFECTIVE, the only issue is the edge case 78
string rot13(const string& str) { // lvl 5 kata, 8/3, shifts letters within a string forward alphabetically by 13 places.    // a=97, z = 122
    string nw;
    for (char c : str) {
        int ind = c;
        if (ind > 64 && ind < 91) {
            cout << "Original Index: " << ind << endl;
            ind -= 52; if (ind != 26) {ind %= 26;cout<<"shaves off"<<endl;}
            nw += ind + 65;
            cout << "new index: " << ind << endl;
        } else if (ind > 96 && ind < 123) {
            ind -= 83; if (ind != 26) {ind %= 26;} //char s = ind+96;
            nw += ind + 96;
        } else {
            nw += c;
        }
    }
    return nw;
}

string rot13Fixed(const string& str) { //best solution of above kata
    // this solution completely sidesteps using an index var
    std::string nw = "";

    for (char c : str) {
        if (c >= 'A' && c <= 'Z') {
            nw += 'A' + (c - 'A' + 13) % 26;
        } else if (c >= 'a' && c <= 'z') {
            nw += 'a' + (c - 'a' + 13) % 26;
        } else {
            nw += c;
        }
    }
    return nw;
}

int countSmileys(vector<string> arr)
{
    int count = 0;
    for (string smile: arr) {
        regex seq("[:;][\\-~]?[)D]");
        if (regex_match(smile, seq)) {
            count++;
            cout << "Added count for smile: \'" << smile << "\'" << endl;
        }
    }
    return count;
}

vector<vector<int>> multiplication_table(int n){ //level 6 kata, multiplication table of N, 8/4 NOT DONE YET, NOT WORKING PROPERLY
    vector<vector<int>> table;
    for (int i = 0; i < n; i++) {
        vector<int> internal;
        for (int j = 0; j < n; j++) {
            internal.push_back((j+1)*(i+1));
        }
        table.push_back(internal);
    }
    printTable(table);
    return table;
}

void printTable(vector<vector<int>> table) {
    for (int i = 0; i < table.size(); i++) {
        for (int j = 0; j < table[i].size(); j++) {
            cout << table[i][j] << " ";
        }
        cout << endl;
    }
}