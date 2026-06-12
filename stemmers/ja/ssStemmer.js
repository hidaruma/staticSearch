/*           ssStemmer.js             */
/*        University of Victoria.    */

/* This file is the initial Japanese stemmer. It normalizes
 * the token with NFKC and otherwise returns it unchanged.
 * This is intended as a safe baseline for Japanese corpora
 * tokenized with ICU, where segmentation happens upstream
 * and aggressive suffix conflation would be risky.
 *
 * It is part of the projectEndings staticSearch
 * project.
 *
 * Free to anyone for any purpose, but
 * acknowledgement would be appreciated. */

/** HOW TO USE:
    var ssStemmer = new SSStemmer();
    var stemmedToken = ssStemmer.stem(token);
 */

/** WARNING:
  * This lib has "use strict" defined. You may
  * need to remove that if you are mixing this
  * code with non-strict JavaScript.
  */

/* jshint strict:false */
/* jshint esversion: 6*/
/* jshint strict: global*/

"use strict";

/*  We use a class to put everything in our
 *  SSStemmer 'namespace' (= staticSearch Stemmer). */

class SSStemmer{
  constructor(){
    //Nothing required.
  }
  /**
   * stem is the core function that takes a single token and returns
   * its normalized version.
   * @param  {String} token The input token
   * @return {String}       the normalized token
   */
   stem(token){
     return token.normalize('NFKC');
   }
}
